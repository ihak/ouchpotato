# Project: Live TV for Google TV

## 1. Project Overview

Develop a native Android TV application that allows users to browse and watch live television channels provided through the Dodear WebTV service available on supported ISP networks.

The existing service is accessible through:

http://www.dodear.com/en/webtv/137080

Currently, users must open a browser, enter the website URL, and manually select a channel. The objective is to replace this experience with a dedicated, remote-control-friendly Android TV application.

The application is primarily intended for personal use on Google TV.

## 2. Core Objectives

- Provide a native Android TV experience.
- Dynamically retrieve the available TV channels.
- Play authorized HLS live streams natively.
- Support complete navigation using a TV remote.
- Allow quick switching between channels.
- Support full-screen playback.
- Allow users to manage favorite channels.
- Remember the last watched channel.
- Handle unavailable streaming services and network interruptions gracefully.
- Operate without a custom backend or WebView.

## 3. Findings from Website Investigation

A HAR file was captured while accessing and playing Ten Sports on the Dodear website.

Original HAR file location:

`/Users/hassanahmed/Downloads/www.dodear.com.har`

The HAR file contains approximately 62 MB of data and 102 recorded requests.

It has already been analysed, with the following findings:

| Property | Finding |
|---|---|
| Total channels discovered | 57 |
| Channel catalogue source | HTML document |
| Separate channel catalogue API | Not observed |
| Channel logos | Available |
| Streaming protocol | HLS |
| Playlist format | M3U8 |
| Video segment format | MPEG-TS |
| Segment duration | Approximately 10 seconds |
| Transport protocol | HTTP |
| Authentication tokens | Not observed |
| Playback cookies | Not observed |
| Playlist encryption | Not observed in tested stream |
| Streaming servers | 192.168.28.72 and 192.168.28.73 |

The channel catalogue is embedded directly in the website HTML.

The website is accessible from the user's home and office broadband networks. Playback stops when switching to a mobile cellular hotspot and resumes after returning to broadband.

This indicates that access to the streaming infrastructure is network-dependent.

Do not assume that the observed IP addresses or channel count will remain constant.

## 4. Technology Stack

Use the following technologies:

| Component | Technology |
|---|---|
| Programming language | Kotlin |
| UI framework | Jetpack Compose for TV |
| Design system | Compose TV Material |
| Video playback | AndroidX Media3 ExoPlayer |
| HLS support | Media3 ExoPlayer HLS |
| Networking | OkHttp |
| HTML parsing | Jsoup |
| Image loading | Coil |
| Local preferences | Jetpack DataStore |
| Architecture | MVVM + Repository |
| Dependency injection | Constructor injection initially |
| Asynchronous operations | Kotlin Coroutines |
| Reactive state | StateFlow |
| Build system | Gradle Kotlin DSL |
| Dependency management | Gradle Version Catalog |
| Testing | JUnit and Compose UI tests |

Use compatible stable dependency versions and document the selected versions.

Avoid unnecessary architectural complexity and dependencies.

## 5. Android Project Configuration

Suggested project configuration:

- Application name: Live TV
- Package name: com.hassan.livetv
- Minimum SDK: 23, subject to dependency compatibility
- Target SDK: Current suitable stable Android SDK
- Language: Kotlin
- UI: Jetpack Compose
- Platform: Android TV / Google TV
- Orientation: Landscape
- Architecture: Single Activity
- Distribution: APK sideloading initially

Configure the Android manifest with:

- INTERNET permission.
- ACCESS_NETWORK_STATE permission.
- Android TV Leanback launcher intent filter.
- Android TV Leanback feature.
- Touchscreen not required.
- Application launcher icon.
- Android TV launcher banner.
- Hardware-accelerated rendering.
- Landscape orientation.

The application must appear in the Google TV application launcher after installation.

### Network Security

The existing Dodear service uses HTTP rather than HTTPS.

Create an Android network security configuration that permits cleartext traffic for the required Dodear endpoints and verified streaming servers.

Prefer narrowly scoped cleartext exceptions.

Do not globally disable network security protections unless strictly required for the initial development build. Document any such temporary exception.

Do not disable TLS certificate validation or bypass access restrictions.

## 6. Application Architecture

Use a lightweight layered architecture.

```text
Presentation Layer
    Compose UI
    ViewModels
    UI State

Data Layer
    Channel Repository
    Preferences Repository
    Remote Channel Data Source
    Local Channel Cache

Core Layer
    Network Configuration
    Playback Controller
    Error Handling
    Utilities
```

Responsibilities must remain clearly separated.

### Presentation layer

Responsible for:

- Rendering screens.
- Handling remote-control interactions.
- Managing focus.
- Rendering loading, success and error states.
- Passing user actions to ViewModels.

### Repository layer

Responsible for:

- Retrieving channel information.
- Parsing and validating channels.
- Managing channel catalogue caching.
- Providing channels to ViewModels.
- Managing favorite channels and last-watched channel.

### Playback controller

Responsible for:

- Media3 player initialization.
- Stream preparation.
- Playback state.
- Channel switching.
- Buffering management.
- Reconnection.
- Error handling.
- Player lifecycle and resource cleanup.

Avoid implementing network requests directly inside Composables.

## 7. Suggested Project Structure

```text
app/
  src/main/
    java/com/hassan/livetv/
      MainActivity.kt

      core/
        network/
          HttpClient.kt
          NetworkMonitor.kt
          NetworkConfig.kt
        playback/
          PlaybackController.kt
          PlaybackState.kt
          PlayerErrorMapper.kt
        util/
          UrlValidator.kt
          Result.kt

      data/
        model/
          Channel.kt
          ChannelCategory.kt
        remote/
          ChannelRemoteDataSource.kt
          ChannelHtmlParser.kt
        local/
          ChannelCache.kt
          PreferencesDataSource.kt
        repository/
          ChannelRepositoryImpl.kt
          PreferencesRepositoryImpl.kt

      domain/
        repository/
          ChannelRepository.kt
          PreferencesRepository.kt

      ui/
        navigation/
          AppNavigation.kt
        home/
          HomeScreen.kt
          HomeViewModel.kt
          HomeUiState.kt
        player/
          PlayerScreen.kt
          PlayerViewModel.kt
          PlayerUiState.kt
        settings/
          SettingsScreen.kt
          SettingsViewModel.kt
        components/
          ChannelCard.kt
          ChannelGrid.kt
          CategoryNavigation.kt
          PlayerOverlay.kt
          LoadingIndicator.kt
          ErrorView.kt
        theme/
          Color.kt
          Typography.kt
          Theme.kt

    res/
      xml/
        network_security_config.xml
      drawable/
      mipmap/
      values/
```

The structure may be adjusted if necessary, but maintain clear separation of responsibilities.

Use a single Gradle application module initially.

## 8. Channel Catalogue Integration

### 8.1 Catalogue endpoint

Use the following initial catalogue URL:

```text
http://www.dodear.com/en/webtv/137080
```

The URL should be configurable internally and should not be repeated throughout the codebase.

Retrieve the HTML document using OkHttp, and parse it using Jsoup.

### 8.2 Channel HTML structure

The website contains channel entries similar to the following:

```html
<a class="list-anc"
   href=""
   data-link="http://www.dodear.com/webtv/?serverpath=http://192.168.28.73/hls/ten_sports_pk_hd.m3u8"
   data-url="http://www.dodear.com/en/webtv/137080"
   title="08 Ten Sports">
    <img class="ar-img check-img"
         src="http://files.dodear.com//channels/images/tensports-14442181375902.png"
         alt="08 Ten Sports">
</a>
```

Use the following Jsoup selector:

```text
a.list-anc
```

Extract:

| Model field | HTML source |
|---|---|
| Channel ID | Last path component of data-url |
| Channel name | title attribute |
| Channel logo | Nested img src attribute |
| Channel page URL | data-url attribute |
| Stream URL | serverpath query parameter inside data-link |

Extract the actual HLS URL from the `serverpath` query parameter.

Do not pass the enclosing web-player URL to Media3.

### 8.3 Parsing requirements

The parser must:

- Handle whitespace and line breaks in attributes.
- Correctly decode HTML entities.
- Handle URL-encoded query parameters.
- Support relative and absolute URLs where applicable.
- Ignore malformed channel entries without failing the entire catalogue.
- Remove duplicate channel IDs.
- Preserve the original channel order.
- Preserve different channel entries even if they share a similar name.
- Validate stream URLs before playback.
- Handle missing channel logos.
- Use the image alt attribute as a fallback when the title is missing.
- Handle an empty catalogue safely.

Do not use regular expressions as the primary HTML parsing mechanism.

Do not hardcode the complete channel list.

The captured list contained 57 channels, but the application must support additions and removals dynamically.

### 8.4 Channel data model

```kotlin
data class Channel(
    val id: String,
    val name: String,
    val displayName: String,
    val logoUrl: String?,
    val pageUrl: String,
    val streamUrl: String,
    val category: ChannelCategory,
    val sortOrder: Int
)
```

The raw channel name may contain ordering prefixes, for example:

- 08 Ten Sports
- 08 PTV Sports3 HD
- 03 AXN
- .00 Saudi Quran Tv
- 09. Ary Music

Generate a clean display name where appropriate, but do not accidentally remove meaningful numbers from names such as 92 News or 24 News.

Use the channel ID as the stable identity.

## 9. Channel Categories

The current HTML does not appear to provide reliable structured category metadata.

Implement a separate local categorization mechanism that can classify channels based on known names and IDs.

Suggested categories:

- All Channels
- Favorites
- Sports
- News
- Entertainment
- Movies
- Kids
- Documentary
- Religious
- Music
- Other

Channels that cannot be classified should remain visible under All Channels and Other.

Keep category mappings isolated from the channel parser so that they can be maintained independently.

Do not exclude an unrecognized channel from the application.

## 10. Channel Catalogue Caching

The application should not depend on retrieving the website successfully every time it launches.

Implement a last-known-good catalogue cache.

Suggested approach:

- Store the normalized channel catalogue as a local JSON file.
- Store the last successful refresh timestamp.
- Use DataStore for user preferences.
- Use atomic file replacement when updating the catalogue.

### Startup behavior

1. Load the cached channel catalogue, if available.
2. Display cached channels immediately.
3. Refresh the catalogue in the background.
4. Replace the cached catalogue after successful parsing and validation.
5. Preserve the previous catalogue if fetching or parsing fails.
6. Display an appropriate connectivity or stale-data message.

Do not overwrite a valid cached catalogue with an empty or malformed result.

Provide a manual Refresh Channels action.

A cached catalogue does not guarantee that its streams remain reachable.

## 11. User Interface Design

Design an original, modern, minimal Android TV interface optimized for viewing from a distance.

Do not reproduce the Dodear website interface.

Use a dark theme with clear typography, high contrast and prominent focus indicators.

The interface must work on both Full HD and 4K televisions.

Avoid layouts that rely on fixed pixel dimensions.

### 11.1 Home screen

The home screen should contain:

- Application title.
- Category navigation.
- Channel grid.
- Search action.
- Refresh action.
- Settings action.
- Last watched channel shortcut, when available.

Suggested layout:

```text
+---------------------------------------------------------+
| Live TV                              Search    Settings |
+---------------------------------------------------------+
|                                                         |
| Categories    | Channel Grid                            |
|               |                                         |
| All Channels  | [Channel] [Channel] [Channel] [Channel]  |
| Favorites     |                                         |
| Sports        | [Channel] [Channel] [Channel] [Channel]  |
| News          |                                         |
| Movies        | [Channel] [Channel] [Channel] [Channel]  |
| Kids          |                                         |
| Other         | [Channel] [Channel] [Channel] [Channel]  |
|               |                                         |
+---------------------------------------------------------+
```

Determine the appropriate number of columns based on available display width.

### 11.2 Channel card

Each channel card should contain:

- Channel logo, when authorized for display by the provider.
- Channel name.
- Favorite indicator, if applicable.
- Distinct focused state.

Provide a text-based fallback when the logo is unavailable.

Focused cards should have:

- Visible border or highlight.
- Slight scale elevation.
- High contrast.
- No layout jump that disrupts neighboring items.

Pressing the OK button on a focused channel opens the player screen.

## 12. Remote Control Navigation

Remote navigation is a primary requirement.

The complete application must be usable without a touchscreen, mouse or keyboard.

Support:

| Remote button | Behavior |
|---|---|
| D-pad Up | Navigate upward |
| D-pad Down | Navigate downward |
| D-pad Left | Navigate left |
| D-pad Right | Navigate right |
| OK / Select | Activate focused element |
| Back | Return to previous screen or dismiss overlay |
| Play/Pause | Toggle playback |
| Channel Up | Switch to next channel, if supported |
| Channel Down | Switch to previous channel, if supported |

### Focus management

- Ensure a meaningful initial focus when a screen opens.
- Preserve the focused channel when returning from playback.
- Preserve scroll position.
- Ensure predictable movement between the category panel and the channel grid.
- Prevent focus traps.
- Ensure loading and error screens contain focusable actions.
- Store focus using stable channel IDs rather than grid positions alone.
- Restore focus appropriately after a catalogue refresh.

Do not switch channels merely because the user moves focus across channel cards.

Use explicit selection.

## 13. Video Playback

Use AndroidX Media3 ExoPlayer with the HLS module.

Required dependencies include:

```text
media3-exoplayer
media3-exoplayer-hls
media3-ui
```

A Media3 PlayerView can be hosted inside Compose using AndroidView if appropriate.

Use custom Compose overlays for TV-friendly playback controls.

### 13.1 Playback proof of concept

Start development by verifying a single authorized HLS stream identified in the supplied HAR.

The captured stream for channel ID 137080 used the Ten Sports HLS endpoint on the ISP network.

Extract the endpoint from the channel entry rather than inventing a streaming URL.

The initial proof of concept must:

1. Initialize ExoPlayer.
2. Load the HLS media item.
3. Prepare the player.
4. Start playback.
5. Render the video.
6. Handle player errors.
7. Release the player correctly.

Test first using an Android TV emulator if available, then on the actual Google TV connected to the supported network.

Do not proceed on the assumption that Chrome playback guarantees Android playback.

If authorization, network restrictions or protected playback requirements are encountered, report them without attempting to bypass them.

### 13.2 Player lifecycle

- Maintain a single active ExoPlayer instance per playback session.
- Do not recreate the player on Compose recomposition.
- Do not create a new player for every focused channel.
- Reuse the active player when changing channels.
- Detach player listeners when no longer required.
- Release the player when the playback session ends.
- Stop or pause playback appropriately when the application moves to the background.
- Prevent screen sleep while video is actively playing.
- Respect Android audio focus.

## 14. Player Screen

The player screen should display full-screen video using the available screen area.

Maintain the video's original aspect ratio.

Do not stretch video to fit the screen.

Provide letterboxing or pillarboxing when necessary.

### Player overlay

The playback overlay should contain:

- Current channel logo, if available.
- Current channel name.
- Live indicator.
- Buffering indicator.
- Play/pause action.
- Previous channel action.
- Next channel action.
- Favorite toggle.
- Channel list action.
- Retry action when necessary.

The overlay should disappear automatically after approximately five seconds of inactivity, unless the user is interacting with it.

Pressing OK or a relevant D-pad button should reveal the overlay again.

### Back button behavior

- If a modal or channel-selection overlay is open, dismiss it.
- Otherwise, if the player controls are visible, dismiss them.
- Otherwise, return to the channel catalogue.
- Restore focus to the last selected channel card.

## 15. Quick Channel Switching

Allow users to change channels without returning to the home screen.

Support:

- Channel Up and Channel Down remote keys, where available.
- Previous and Next controls in the playback overlay.
- A quick channel-selection panel accessible from the player.

Suggested quick-switch panel:

```text
+-----------------------------------------------+
|                                               |
|                 LIVE VIDEO                    |
|                                               |
+-----------------------------------------------+
| Previous    Current Channel    Next           |
+-----------------------------------------------+
| [Channel] [Channel] [Channel] [Channel]       |
+-----------------------------------------------+
```

When switching channels:

1. Update the selected channel.
2. Cancel pending retries for the previous channel.
3. Replace the current media item.
4. Prepare the player.
5. Start playback.
6. Update the playback overlay.
7. Persist the last watched channel after successful playback.

Use the currently active filtered channel list for previous and next navigation.

Do not preload video streams for all channels.

Prevent overlapping playback requests when users switch channels rapidly.

## 16. Live Streaming Behavior

The observed HLS stream uses approximately ten-second MPEG-TS segments.

Use Media3's standard live-stream handling and buffering configuration initially.

Do not implement custom playlist fetching or segment downloading.

The player must handle:

- Periodic playlist refresh.
- Changing media sequence numbers.
- Relative segment URLs.
- Temporary segment unavailability.
- Live playback position.
- Buffering.
- Stream discontinuities.

Do not enable unsupported seek or time-shifting controls by default.

If the user falls behind the available live window, recover by returning to a valid live playback position.

The application should not promise low-latency playback because the server controls segment duration and the live streaming configuration.

## 17. Playback Error Handling

Define application-level playback states.

```kotlin
sealed interface PlaybackState {
    data object Idle : PlaybackState
    data object Connecting : PlaybackState
    data object Buffering : PlaybackState
    data object Playing : PlaybackState
    data object Paused : PlaybackState
    data object Reconnecting : PlaybackState

    data class Error(
        val message: String,
        val retryable: Boolean
    ) : PlaybackState
}
```

Handle:

- Network disconnected.
- Streaming server unreachable.
- Connection timeout.
- HTTP errors.
- Invalid playlist.
- Expired or changed streaming URL.
- Unsupported media format.
- Missing video or audio decoder support.
- Temporary buffering.
- Stream stopped unexpectedly.
- Authorization-related HTTP errors.

Display user-friendly error messages.

Example:

"Unable to play this channel. Please ensure your TV is connected to a supported ISP network."

Provide focusable actions such as:

- Retry
- Change Channel
- Back to Channels
- Refresh Catalogue

Do not expose raw stack traces to users.

## 18. Automatic Reconnection

Implement bounded retry behavior for transient network and playback failures.

Suggested retry intervals:

- First retry: 2 seconds.
- Second retry: 5 seconds.
- Third retry: 10 seconds.

After the final attempt, display an actionable error state.

Requirements:

- Retry only recoverable failures.
- Avoid infinite retry loops.
- Avoid duplicating Media3's internal retries unnecessarily.
- Cancel retries when the user changes channels.
- Cancel retries when leaving the player screen.
- Attempt recovery when connectivity changes, if the playback session remains active.
- Do not retry authorization failures by bypassing restrictions.

## 19. Network Monitoring

Use Android ConnectivityManager and network callbacks to monitor connectivity changes.

Do not assume that normal internet access means the Dodear streaming servers are reachable.

Distinguish between:

- No network connection.
- Catalogue website unavailable.
- Streaming server unreachable.
- Individual channel unavailable.

Use actual catalogue or playback requests to determine service reachability.

Do not rely solely on Android's internet validation result.

Do not continuously ping the streaming infrastructure.

Use reasonable HTTP timeouts and bounded retries.

## 20. Favorites

Allow users to add and remove favorite channels.

Persist favorite channel IDs using DataStore.

Requirements:

- Favorites must survive application restarts.
- Favorites must remain associated with stable channel IDs.
- Changes must be reflected immediately.
- Favorites should have a dedicated category.
- An empty Favorites category should show an appropriate empty state.
- Removed or temporarily unavailable channels should not crash the favorites screen.

Provide a favorite action from:

- The player overlay.
- Optionally, a channel-card context menu.

Preserve favorites when refreshing the catalogue.

## 21. Last Watched Channel

Persist:

- Last successfully played channel ID.
- Last watched timestamp.
- Last selected category, if useful.

On application launch, provide a shortcut to resume watching the last channel.

Add a setting to enable or disable automatically playing the last watched channel.

Default behavior:

Open the home screen without automatically starting video.

If automatic playback is enabled and the last watched channel is unavailable, return to the home screen gracefully.

## 22. Search

Allow users to search channels using the TV's supported keyboard input.

Search should:

- Be case insensitive.
- Search channel display names.
- Respond as the query changes.
- Search against the locally loaded catalogue.
- Work without an additional network request.
- Display an empty state when no matches are found.

Ensure the search screen is fully navigable using the TV remote.

## 23. Settings Screen

Include the following settings:

### Playback

- Automatically play last watched channel.
- Automatic reconnection enabled or disabled.

### Catalogue

- Refresh channels.
- Last successful catalogue refresh timestamp.
- Current number of available channels.

### Application

- Application version.
- About application.
- Basic network and playback diagnostics.

Avoid showing unnecessary technical options in the initial settings interface.

Keep advanced diagnostic information in a separate section.

## 24. Security and Privacy

The application must:

- Require only necessary Android permissions.
- Avoid collecting personal information.
- Avoid collecting viewing analytics.
- Avoid third-party analytics SDKs.
- Avoid unnecessary background services.
- Avoid exposing a streaming proxy or relay.
- Avoid downloading or recording live streams.
- Avoid redistributing channel content.
- Respect ISP access restrictions and authorization requirements.
- Validate parsed URLs and any redirects before requesting them.
- Restrict requests to verified catalogue, image and streaming endpoints.

Because the provider uses HTTP, document that transport is not encrypted.

Keep the HAR file outside version control because it may contain network information, cookies and captured media.

Do not embed the original HAR file in the APK.

Use an appropriately sanitized HTML fixture for parser testing.

## 25. Performance Requirements

- Maintain smooth D-pad navigation.
- Use lazy layouts for channel grids.
- Use stable item keys based on channel IDs.
- Cache channel logos.
- Avoid decoding oversized images unnecessarily.
- Avoid unnecessary recompositions.
- Perform network requests and HTML parsing off the main thread.
- Avoid running multiple ExoPlayer instances simultaneously.
- Keep memory consumption suitable for lower-spec Google TV devices.
- Avoid fetching streams until the user actually selects a channel.

Initial performance target:

- Display cached channels promptly after launch.
- Acknowledge channel selection immediately through the UI.
- Begin playback as soon as the stream permits.
- Avoid UI freezes during buffering or network failures.

Actual playback startup time depends on the streaming server and HLS configuration.

## 26. Testing Strategy

### Unit tests

Implement tests for:

- HTML parsing.
- Channel ID extraction.
- Stream URL extraction.
- Multiline stream URLs.
- URL-encoded parameters.
- Relative image URLs.
- Missing channel logos.
- Malformed channel entries.
- Duplicate channel IDs.
- Similar channel names with different IDs.
- Category mapping.
- Channel name normalization.
- Search functionality.
- Favorite persistence.
- Catalogue cache fallback.
- Retry behavior.

Use sanitized local HTML fixtures and mocked HTTP responses rather than making automated tests depend on the live ISP service.

### UI tests

Cover:

- Home screen rendering.
- Channel selection.
- Category filtering.
- Favorites.
- Search.
- Loading and error states.
- Returning from the player.
- Focus restoration.

### Manual Android TV testing

Verify:

- APK installation on Google TV.
- Application visibility in the TV launcher.
- Cold application startup.
- Navigation using only a remote control.
- Channel selection.
- Full-screen playback.
- Channel switching.
- Playback overlay visibility.
- Back navigation.
- Favorite persistence after restarting.
- Network interruption during playback.
- Recovery after connectivity is restored.
- Behavior on an unsupported network.
- Behavior when the catalogue website is unavailable.
- Behavior when a channel logo fails to load.
- Application backgrounding and resuming.
- Repeated channel switching without resource leaks.

Real-device playback verification is mandatory before marking the application complete.

## 27. Implementation Phases

### Phase 1: Project Setup and Playback POC

Deliverables:

- Native Android TV project.
- Gradle dependency configuration.
- Android TV manifest.
- Launcher icon and banner.
- HTTP network configuration.
- Compose-based playback screen.
- Single-channel HLS playback.
- Player lifecycle management.
- Basic playback error handling.

Acceptance criteria:

- APK installs on Google TV.
- App appears in the TV launcher.
- An authorized channel plays successfully.
- Playback stops or releases resources appropriately when leaving the screen.

### Phase 2: Dynamic Channel Catalogue

Deliverables:

- HTML retrieval.
- Jsoup parser.
- Channel data model.
- Channel repository.
- Catalogue caching.
- Channel logo loading.

Acceptance criteria:

- All valid channels in the current website catalogue are extracted.
- Channel list is not hardcoded.
- Channel names, IDs and playback URLs are correct.
- Invalid entries do not crash the application.

### Phase 3: TV Home Screen

Deliverables:

- Original Compose for TV interface.
- Channel grid.
- Category navigation.
- Remote focus management.
- Loading, error and empty states.
- Search.

Acceptance criteria:

- All listed channels can be browsed using the remote control.
- Focus is visually clear.
- No touch interaction is required.
- The application remains responsive while retrieving channels.

### Phase 4: Complete Playback Experience

Deliverables:

- Full-screen playback.
- Player overlay.
- Previous and next channel controls.
- Quick channel selection.
- Remote media key handling.
- Focus restoration.
- Automatic reconnection.

Acceptance criteria:

- Channels can be changed without returning to the home screen.
- Only one player renders video at a time.
- Playback failures are handled gracefully.
- Rapid channel switching does not leave multiple active playback sessions.

### Phase 5: Personalization

Deliverables:

- Favorites.
- Last watched channel.
- Settings.
- Automatic last-channel playback preference.
- Manual catalogue refresh.

Acceptance criteria:

- User preferences survive application restarts.
- Catalogue refresh preserves favorites.
- Missing channels do not cause crashes.

### Phase 6: Final Testing and Delivery

Deliverables:

- Completed source code.
- Automated tests.
- Debug APK.
- Release build configuration.
- README.
- Installation instructions.
- Known issues and limitations.

Acceptance criteria:

- Application builds successfully.
- Unit tests pass.
- Application is verified on the target Google TV.
- All core features are accessible using the remote.
- No known critical crashes or playback resource leaks remain.

## 28. Out of Scope for Initial Version

- User accounts.
- Custom backend services.
- Subscription management.
- Electronic Program Guide (EPG).
- Cloud synchronization.
- Video recording.
- Offline video playback.
- Casting.
- Picture-in-picture.
- Third-party IPTV playlist importing.
- Mobile and tablet interfaces.
- Google Play Store publication.

These features should not delay the initial release.

## 29. Build and Deployment

Provide documented commands for:

```bash
./gradlew assembleDebug
```

```bash
./gradlew testDebugUnitTest
```

Support installation using ADB:

```bash
adb devices
```

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

For wireless Android TV debugging, provide instructions appropriate to the actual TV and Android OS version, including pairing where required.

Do not assume wireless ADB is enabled by default.

Do not commit signing keys, local SDK paths or machine-specific configuration files.

## 30. Developer Instructions

Follow these instructions during implementation:

1. Inspect the available development environment and existing project files.
2. If no project exists, initialize a new native Android TV project.
3. Use compatible stable libraries.
4. Implement the application incrementally according to the specified phases.
5. Start with the single-channel playback proof of concept.
6. Resolve compilation errors before moving to later phases.
7. Do not mock successful playback or claim successful device testing without verification.
8. Keep business logic separate from UI components.
9. Avoid unnecessary boilerplate and overengineering.
10. Add meaningful unit tests alongside implementation.
11. Run relevant build and test commands after each major phase.
12. Document any assumptions, limitations or deviations from the brief.
13. Request clarification only when a decision materially affects the application architecture or scope.
14. Maintain a README containing setup instructions, architecture, network requirements and deployment steps.

The desired outcome is a reliable, polished, lightweight Android TV application that replaces browser-based channel navigation with a native live television experience.
