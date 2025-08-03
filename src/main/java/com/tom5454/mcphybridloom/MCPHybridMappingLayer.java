package com.tom5454.mcphybridloom;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import org.gradle.api.logging.Logger;

import net.fabricmc.loom.api.mappings.layered.MappingLayer;
import net.fabricmc.loom.api.mappings.layered.MappingsNamespace;
import net.fabricmc.loom.configuration.providers.mappings.intermediary.IntermediaryMappingLayer;
import net.fabricmc.loom.configuration.providers.mappings.utils.DstNameFilterMappingVisitor;
import net.fabricmc.mappingio.MappedElementKind;
import net.fabricmc.mappingio.MappingVisitor;
import net.fabricmc.mappingio.adapter.ForwardingMappingVisitor;
import net.fabricmc.mappingio.adapter.MappingSourceNsSwitch;
import net.fabricmc.mappingio.format.ProGuardReader;

public record MCPHybridMappingLayer(Path clientMappings, Path serverMappings, Path mcpMappings, boolean nameSyntheticMembers,
		Logger logger) implements MappingLayer {
	public static final String MOJANG = "MojangOfficial";
	private static final Pattern SYNTHETIC_NAME_PATTERN = Pattern.compile("^(access|this|val\\$this|lambda\\$.*)\\$[0-9]+$");

	public MCPHybridMappingLayer(Path clientMappings, Path serverMappings, Path mcpMappings, boolean nameSyntheticMembers,
			Logger logger) {
		this.clientMappings = clientMappings;
		this.serverMappings = serverMappings;
		this.mcpMappings = mcpMappings;
		this.nameSyntheticMembers = nameSyntheticMembers;
		this.logger = logger;
	}

	private static void readProguardFile(Path path, Map<String, String> mcpClass, Map<String, String> officialToMCP) throws IOException {
		try (BufferedReader rd = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
			String line;
			while((line = rd.readLine()) != null) {
				line = line.trim();
				if (line.isEmpty() || line.startsWith("#")) continue;
				if (line.endsWith(":")) { // class: <deobf> -> <obf>:
					int pos = line.indexOf(" -> ");
					if (pos < 0) throw new IOException("invalid proguard line (invalid separator): "+line);
					if (pos == 0) throw new IOException("invalid proguard line (empty src class): "+line);
					if (pos + 4 + 1 >= line.length()) throw new IOException("invalid proguard line (empty dst class): "+line);

					String name = line.substring(0, pos).replace('.', '/');
					String mappedName = line.substring(pos + 4, line.length() - 1).replace('.', '/');
					String mcpName = mcpClass.get(mappedName);
					officialToMCP.put(name, mcpName);
				}
			}
		}
	}

	@Override
	public void visit(MappingVisitor mappingVisitor) throws IOException {
		try {
			System.out.println("Running MCP Hybrid Remapper");

			Map<String, String> mcpClass = new HashMap<>();
			try(ZipFile zf = new ZipFile(mcpMappings.toFile())) {
				ZipEntry ze = zf.getEntry("config/joined.tsrg");
				try(BufferedReader rd = new BufferedReader(new InputStreamReader(zf.getInputStream(ze)))) {
					String ln;
					while((ln = rd.readLine()) != null) {
						String[] sp = ln.split(" ");
						if(!ln.startsWith("\t")) {
							mcpClass.put(sp[0], sp[1]);
						}
					}
				}
			}
			System.out.println("Loaded Obf -> MCP class names");

			Map<String, String> officialToMCP = new HashMap<>();
			readProguardFile(clientMappings, mcpClass, officialToMCP);
			readProguardFile(serverMappings, mcpClass, officialToMCP);
			System.out.println("Loaded Official -> MCP class names");

			ForwardingMappingVisitor mcpSwitch = new ForwardingMappingVisitor(mappingVisitor) {
				@Override
				public void visitDstName(MappedElementKind targetKind, int namespace, String name) throws IOException {
					if(targetKind == MappedElementKind.CLASS) {
						name = officialToMCP.get(name);
					}
					super.visitDstName(targetKind, namespace, name);
				}
			};
			System.out.println("Initialized Official -> MCP remapper");

			// Filter out field names matching the pattern
			DstNameFilterMappingVisitor nameFilter = new DstNameFilterMappingVisitor(mcpSwitch, SYNTHETIC_NAME_PATTERN);

			// Make official the source namespace
			MappingSourceNsSwitch nsSwitch = new MappingSourceNsSwitch(nameSyntheticMembers ? mcpSwitch : nameFilter, MappingsNamespace.OFFICIAL.toString());

			try (BufferedReader clientBufferedReader = Files.newBufferedReader(clientMappings, StandardCharsets.UTF_8);
					BufferedReader serverBufferedReader = Files.newBufferedReader(serverMappings, StandardCharsets.UTF_8)) {
				ProGuardReader.read(clientBufferedReader, MappingsNamespace.NAMED.toString(), MappingsNamespace.OFFICIAL.toString(), nsSwitch);
				ProGuardReader.read(serverBufferedReader, MappingsNamespace.NAMED.toString(), MappingsNamespace.OFFICIAL.toString(), nsSwitch);
			}

			System.out.println("Official remapper finished");
		} catch (Throwable e) {
			e.printStackTrace(System.err);
			throw e;
		}
	}

	@Override
	public MappingsNamespace getSourceNamespace() {
		return MappingsNamespace.OFFICIAL;
	}

	@Override
	public List<Class<? extends MappingLayer>> dependsOn() {
		return List.of(IntermediaryMappingLayer.class);
	}
}
