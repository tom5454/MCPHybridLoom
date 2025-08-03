package com.tom5454.mcphybridloom;

import org.gradle.api.Project;
import org.gradle.api.artifacts.Dependency;

import net.fabricmc.loom.LoomGradleExtension;

public class MCPHybridLoomExtention {
	private Project project;

	public MCPHybridLoomExtention(Project project) {
		this.project = project;
	}

	public Dependency mappings() {
		return LoomGradleExtension.get(project).layered(s -> {
			s.addLayer(new MCPHybridMappingSpec());
		});
	}
}
