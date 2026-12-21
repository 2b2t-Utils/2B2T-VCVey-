# 2B2T-VCVey!

An example of the OyVey base with a simple voice chat module default pointed at existing hosted API for 2b2t

API for self hosting: https://github.com/2b2t-Utils/2B2T-Voice-Chat-API

Original base: https://github.com/mioclient/oyvey-ported

Brought to you by dynamica!

---

**A developer reference, not a client to play with.** This project shows how to port 2b2tVC proximity voice chat into
your own Minecraft client. It's the OyVey base (Fabric, Minecraft 1.21.11) stripped down to the voice chat and what it
needs: the voice chat is wired in as an ordinary module, HUD element and command, so you can see every piece working
together, then copy the voice code into your client and hook it up to your own module, settings and event systems.

Once ported, your client connects to the community relay `wss://2b2tvc.fun`, and your users hear the players near
them on 2b2t: the same proximity chat as everyone using the VC Mod, the Meteor addon, the RusherHack plugin or the
Voice Chat Bridge.

## What's in it

All the base's combat, movement, player, render and misc modules are gone. What's left:

| | |
|---|---|
| **VoiceChat** (Voice tab) | the voice chat: talk mode (push to talk or open mic), keys, mic and output volume, threshold, mute and deafen, stereo, friends only, devices, status messages |
| **VoiceHud** (HUD) | the VC Mod's voice panel: connection status and who's talking. Move it with the HudEditor |
| **ClickGui** / **HudEditor** | the base's GUI (Right Shift) and HUD editor, to configure the two above |
| `.vc` | voice status, per-player mute and volume, mic and speaker selection, reconnect, `debug` |
| `.bind` `.toggle` `.friend` `.prefix` `.help` | the base's commands (friends feed the friends-only setting) |

## Requirements

| | |
|---|---|
| JDK | 21 or newer |
| Build | Gradle (wrapper included) with Fabric Loom |
| Reference target | Minecraft 1.21.11, Fabric Loader 0.18.4, Fabric API 0.141.1 |
| Opus | [Concentus](https://github.com/jaredmdobson/concentus) `io.github.jaredmdobson:concentus:1.0.2`, pure Java |

The voice code itself is plain Java 21 with no Minecraft or Fabric imports, except `McBridge.java`, so it ports to any
Minecraft version and any client base.

## Run the reference

```bash
./gradlew runClient      # a dev client with everything loaded
./gradlew build          # -> build/libs/
```

A prebuilt jar for Minecraft 1.21.11 is on the [releases page](https://github.com/2b2t-Utils/2B2T-VCVey-/releases).

On Windows: `.\gradlew.bat runClient`. The first build downloads Gradle, Minecraft and Fabric. In game, open the
ClickGUI, turn on **VoiceChat** in the **Voice** tab and join 2b2t; chat shows `connected to voice relay 2b2tvc.fun`.

Voice is end-to-end encrypted with a key signed by the account's Minecraft chat key, so an account with chat turned off
(Microsoft account settings) can't be heard. The chat key only signs the voice identity, inside the game: all that's
sent is its public half, the same one Minecraft already gives every server the player joins. If No Chat Reports is
installed, the client says so in chat: remove it, or allow chat signing for 2b2t in its settings. `.vc debug` shows why
voice works or doesn't, for you and for each player near you. The relay only accepts clients from after end-to-end
voice: this reference 0.2.0, VC Mod 0.2.0, Voice Chat Bridge 0.2.0, the Meteor addon 0.2.0 or the Rusher plugin 1.1.0.

## Porting guide

### 1. Copy the voice code

Copy `src/main/java/vcrelay/client/voice/` into your client and rename the package (for example to
`yourclient.voice`). Leave out `ui/` if you'll draw your own HUD. Everything in it is self-contained:

```
voice/
  VoiceClient.java       the engine: relay link + UDP voice + mic + mixer. RELAY_URL and SERVERS live here
  VoiceConfig.java       live settings the audio threads read (talk mode, threshold, gains, devices, mute, ...)
  GameBridge.java        the only seam to Minecraft (interface)
  McBridge.java          GameBridge for 1.21.11: the one file to adapt to your Minecraft version and mappings
  VoiceManager.java      lifecycle wiring (Fabric events) + per-player volumes: adapt to your event system
  VcLog.java             logger
  audio/                 mic capture + Opus encode, jitter buffer + Opus decode + mixer, javax.sound devices
  net/                   UDP voice (stock Simple Voice Chat framing)
  relay/                 RelayLink (the relay's websocket and login), E2e (end-to-end encryption), SafeText,
                         ServerMatcher
  codec/                 the relay + voice wire codec
  ui/                    optional: the VC Mod's HUD panel (layout, Arial + icon atlases, theme, canvas)
```

### 2. Add Opus

Bundle Concentus in your jar. With Loom:

```kotlin
include(implementation("io.github.jaredmdobson:concentus:1.0.2")!!)
```

### 3. Implement `GameBridge`

`McBridge` is the reference. Your version must provide:

| Method | What it returns or does |
|---|---|
| `currentServerHost()` | the address of the server you're connected to (`ServerData.ip`), or null |
| `joinServer(serverId)` | `sessionService().joinServer(profileId, accessToken, serverId)`, the same call vanilla makes when joining an online-mode server. The token only ever goes to Mojang |
| `username()` | the logged-in account's name |
| `visiblePlayers(cap)` | the loaded players other than you, with their distance to you, nearest first, at most `cap` |
| `listenerPose()` | your camera position and yaw, plus every loaded player's head position (for positional audio) |
| `playerName(uuid)` | a player's name from the tab list, or null |
| `chat(text, error)` / `actionBar(text)` | show a status line to the user; run it on the game thread |
| `profileKeys()` | the chat key's public half and Mojang's certificate for it (`getProfileKeyPairManager().prepareKeyPair()`), a signer that signs each session's end-to-end identity with the private half inside the game (the voice code never gets the private key), and, through `missingKeyHint()`, a likely reason when there's no key (No Chat Reports), and Mojang's validator for everyone else's (`services().profileKeySignatureValidator()`, or `getProfileKeySignatureValidator()` before 1.21.11) |

`VoiceClient` already seals every microphone frame (`link.e2e().seal`) and opens every sound frame (`open`) before
decoding, and drops whatever can't be. Keep it that way when you adapt it: an unsealed frame is audio the relay can
hear, and nobody else can.

### 4. Wire the lifecycle

`VoiceManager` shows the calls; hook them to your client's events:

| When | Call |
|---|---|
| client start | `new VoiceClient(config, new McBridge(config), "yourclient/1.0")` |
| play connection starts | `onSessionStart()` |
| joined a server | `onJoin()` |
| disconnected | `onDisconnect()` |
| client closing | `shutdown()` |
| every client tick | `onTick()`, only while the feature is on |
| feature on / off | `setActive(true / false)` |

### 5. Drive it from your settings

Every tick, copy your settings into `VoiceConfig` and push the keys, like `features/modules/voice/VoiceChatModule.java`
does:

- `config.activation`, `vadThresholdDb`, `micGain`, `volume`, `directional`, `statusMessages`, `micDevice`,
  `speakerDevice` (call `restartAudio()` after a device change);
- `setMuted(...)`, `setDeafened(...)`;
- `setPushToTalk(down)` and `setWhisperKey(down)` **every tick**, and pass `false` while any screen is open so typing in
  chat never keys the mic. A key state that isn't refreshed for half a second counts as released.

### 6. Show it

For a HUD, read `status()`, `transmitting()`, `whispering()`, `talking()` and `nameOf(uuid)`; text from `nameOf` and
`problem()` is already cleaned. `features/modules/hud/VoiceHudModule.java` draws the VC Mod's panel with `ui/`.
For commands, `features/commands/impl/VoiceCommand.java` covers status, per-player volume (`findPlayer`,
`config.setPlayerVolume`), devices (`audio/AudioDevices`) and `reconnect()`.

### 7. Ship it

- Keep `RELAY_URL` pointing at `wss://2b2tvc.fun/v1/control` to join everyone else's proximity chat (or at your own
  relay, see the [API](https://github.com/2b2t-Utils/2B2T-Voice-Chat-API)'s README).
- Add `"breaks": {"vcmod": "*", "vcrelay-shim": "*"}` to your `fabric.mod.json`, as this example does: two voice
  clients logged into the relay as the same player keep kicking each other.
- When the API's `codec/` or `shim/` core changes, copy them over again into `codec/` and `relay/` and redo the package
  rename.

## What you get for free

Everything the API's client core and the VC Mod do against a hostile relay comes with the code: end-to-end encrypted
voice, so the relay can't listen in; validated, rate-limited relay messages; Mojang logins bound to the relay's name, so
a relay can't reuse your login anywhere else; proximity sent as bands, never coordinates; voice that stops with the
relay link; the voice address must be the relay's own host; capped inbound UDP and at most 64 voices; a soft limiter
that never exceeds -6 dBFS; only proximity audio from players your client has loaded; a microphone that reconnects if
it's unplugged.

## Credits

- Brought to you by dynamica.
- Base: [oyvey-ported](https://github.com/mioclient/oyvey-ported) by 3arthqu4ke, alpha432 and cattyn (MIT).
- Voice chat API and relay: [2B2T-Voice-Chat-API](https://github.com/2b2t-Utils/2B2T-Voice-Chat-API) by 2b2t-Utils.
- Opus: [Concentus](https://github.com/jaredmdobson/concentus) (BSD).
- Voice framing: compatible with [Simple Voice Chat](https://github.com/henkelmax/simple-voice-chat).

License: MIT, see [LICENSE](LICENSE).

## License

MIT, see [LICENSE](LICENSE).
