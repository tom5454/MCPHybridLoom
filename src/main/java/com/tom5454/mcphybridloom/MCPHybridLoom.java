package com.tom5454.mcphybridloom;

import org.gradle.api.Plugin;
import org.gradle.api.Project;

public class MCPHybridLoom implements Plugin<Project> {

	@Override
	public void apply(Project project) {
		project.getExtensions().create("mcphl", MCPHybridLoomExtention.class, project);
		project.getRepositories().maven(r -> {
			r.setName("forge");
			r.setUrl("https://maven.minecraftforge.net");
		});
	}

}
