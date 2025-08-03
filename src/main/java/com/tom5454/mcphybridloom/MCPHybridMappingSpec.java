package com.tom5454.mcphybridloom;

import java.io.UncheckedIOException;
import java.nio.file.Path;

import net.fabricmc.loom.api.mappings.layered.MappingContext;
import net.fabricmc.loom.api.mappings.layered.spec.MappingsSpec;
import net.fabricmc.loom.configuration.providers.minecraft.MinecraftVersionMeta;
import net.fabricmc.loom.util.download.DownloadException;

public record MCPHybridMappingSpec() implements MappingsSpec<MCPHybridMappingLayer> {
	private static final String MANIFEST_CLIENT_MAPPINGS = "client_mappings";
	private static final String MANIFEST_SERVER_MAPPINGS = "server_mappings";

	@Override
	public MCPHybridMappingLayer createLayer(MappingContext context) {
		System.out.println("MCP Hybrid Layer loading data...");
		final MinecraftVersionMeta versionInfo = context.minecraftProvider().getVersionInfo();
		final MinecraftVersionMeta.Download clientDownload = versionInfo.download(MANIFEST_CLIENT_MAPPINGS);
		final MinecraftVersionMeta.Download serverDownload = versionInfo.download(MANIFEST_SERVER_MAPPINGS);

		if (clientDownload == null) {
			throw new RuntimeException("Failed to find official mojang mappings for " + context.minecraftVersion());
		}

		final Path clientMappings = context.workingDirectory("mojang").resolve("client.txt");
		final Path serverMappings = context.workingDirectory("mojang").resolve("server.txt");
		Path mcpMappings;

		try {
			context.download(clientDownload.url())
			.sha1(clientDownload.sha1())
			.downloadPath(clientMappings);

			context.download(serverDownload.url())
			.sha1(serverDownload.sha1())
			.downloadPath(serverMappings);

			mcpMappings = context.resolveMavenDependency("de.oceanlabs.mcp:mcp_config:" + versionInfo.id() + "@zip");
		} catch (DownloadException e) {
			throw new UncheckedIOException("Failed to download mappings", e);
		}

		System.out.println("MCP Hybrid Layer created");
		return new MCPHybridMappingLayer(
				clientMappings,
				serverMappings,
				mcpMappings,
				false,
				context.getLogger()
				);
	}
}
