## ADDED Requirements

### Requirement: One jar supports Minecraft 26.4 and 26.4.1
A single Voluminous Energy jar SHALL load and run on Minecraft 26.4 with NeoForge 26.4.0.6-beta or later, and on Minecraft 26.4.1. On an older NeoForge build the game SHALL report the required NeoForge version instead of loading Voluminous Energy.

#### Scenario: Dedicated server on Minecraft 26.4.1
- **WHEN** a dedicated server on Minecraft 26.4.1 with NeoForge 26.4.1.3-beta starts with the jar in `mods`
- **THEN** the server finishes starting and Voluminous Energy blocks, items, and machines are registered

#### Scenario: Minecraft 26.4 on the minimum NeoForge build
- **WHEN** a dedicated server on Minecraft 26.4 with NeoForge 26.4.0.6-beta starts with the same jar
- **THEN** the server finishes starting and Voluminous Energy blocks, items, and machines are registered

#### Scenario: NeoForge older than the minimum
- **WHEN** a player starts Minecraft 26.4 on NeoForge 26.4.0.5-beta with the jar in `mods`
- **THEN** the game reports that Voluminous Energy requires NeoForge 26.4.0.6-beta or later

#### Scenario: Bucket inserted into a machine on Minecraft 26.4.1
- **WHEN** a hopper or pipe offers an empty Bucket to a Distillation Unit's bucket slot on Minecraft 26.4.1
- **THEN** the slot accepts the Bucket and the server keeps running
