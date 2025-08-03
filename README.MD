# MCP Hybrid Loom Gradle Plugin

Use MCP + Official hybrid mappings (like on Forge) on Fabric Loom with Minecraft 1.14-1.16.  
Build for [CustomPlayerModels](https://github.com/tom5454/CustomPlayerModels)  

## Usage

Add my maven to your `settings.gradle`

```gradle
maven {
	name = "tom5454 maven"
	url = "https://raw.githubusercontent.com/tom5454/maven/main"
}
```

Then import the plugin

```gradle
plugins {
	id 'fabric-loom' version ...
	id 'mcp-hybrid-loom' version '1.0.0'
}
...
```

Use the mappings:

```gradle
...
dependencies {
	//to change the versions see the gradle.properties file
	minecraft "com.mojang:minecraft:${project.minecraft_version}"
	mappings mcphl.mappings()
	...
}
...
```