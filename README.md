# Namespace Suggestions

Namespace Suggestions broadens Minecraft command completion for namespaced identifiers. When a query has no namespace, it can match identifier paths or namespaces across installed mods. It ranks exact and prefix matches before looser matches. On clients, it can request additional names from an unmodified server when local registry suggestions are unavailable.

The mod runs on both clients and dedicated servers. The server mixin expands resource and tag filtering; client mixins rank suggestions and optionally make standard command suggestion requests. It does not add registry entries or a custom network protocol. Existing vanilla command parsing and execution are unchanged.

## Supported versions

- Minecraft Java Edition 26.2
- Fabric Loader 0.19.5 or later in the 0.19 line
- Java 25 or later

Install the jar on the client for local completion and ranking. Install it on a dedicated server for server-computed completions. For consistent suggestions, install it on both sides. No Fabric API or additional mod is required.

## Build and tests

Run `./gradlew clean build`. The build runs logic tests, injected suggestion tests, and a Mixin audit. The release jar is written to `build/libs/namespace-suggestions-1.0.3.jar`.

The repository includes `tools/make-test-datapack.py` for creating a disposable datapack from a local Minecraft 26.2 server jar. Use a separate test world and server. See the script's help for invocation details.

## Settings

The optional config file is `config/namespace_suggestions.json`. It is read at startup and is not rewritten by the mod.

```json
{
  "enabled": true,
  "matchMode": "segment",
  "substringMinLength": 3,
  "rankSuggestions": true,
  "preferVanilla": true,
  "askServerFallback": true
}
```

`matchMode` accepts `segment` or `substring`. Substring matches require at least two characters. Invalid config is left in place and the mod logs a warning before using defaults.

## Data and network behavior

The mod reads the config file above. It does not write player, world, or account data. When `askServerFallback` is enabled, the client sends standard Minecraft command suggestion requests to the connected server and keeps a short-lived in-memory cache. The server handles these requests through vanilla command suggestion behavior. The mod introduces no custom payload channel and sends no analytics or telemetry.

## Known limitations and test status

- Providers with their own filtering may bypass the shared resource-filter hook.
- Brigadier command literals are unchanged.
- Server responses are capped by vanilla behavior; broad queries can omit matches.
- Some client popup and cursor-routing behavior requires an in-game client test. Automated tests exercise matching, ranking, fallback merging, registry routing and mixin loading, but do not prove every visible popup case.
- Minecraft versions other than 26.2 are not supported by this release.

## Credits and relationship to similar projects

This implementation was written from scratch. Related projects that address command suggestions include [Suggestion Provider Fix](https://modrinth.com/mod/suggestionproviderfix), [Suggestions Fix](https://modrinth.com/mod/suggestions-fix), [Suggestion Tweaker](https://modrinth.com/mod/suggestion-tweaker), and [Smart Completion](https://modrinth.com/mod/smart-completion). Namespace Suggestions is not affiliated with those projects or their authors.

The project is licensed under MIT; see [LICENSE](LICENSE).
