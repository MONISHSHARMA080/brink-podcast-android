# Brink Podcast Android — Feature Map

Shared user-facing vocabulary mapping every route, persistent surface, modal sheet, and core state owner to its source files. Use this map when scoping changes, adding `testTag`s, or verifying runtime flows.

## 1. Top-Level Navigation (`BrinkRoute`)

Defined in `app/src/main/kotlin/com/brink/podcast/navigation/BrinkRoute.kt`.

| Route | Tab / Entry Point | Screen Composable | ViewModel | Recommended `testTag` Prefix |
| --- | --- | --- | --- | --- |
| `BrinkRoute.Home` | Bottom dock — Home | `ui/home/HomeScreen.kt` | `ui/home/HomeViewModel.kt` | `screen_home_*` |
| `BrinkRoute.Library` | Bottom dock — Library | `ui/library/LibraryScreen.kt` | `ui/library/LibraryViewModel.kt` | `screen_library_*` |
| `BrinkRoute.Search` | Bottom dock — Search | `ui/search/SearchScreen.kt` | `ui/search/SearchViewModel.kt` | `screen_search_*` |
| `BrinkRoute.Settings` | Bottom dock — Settings | `ui/settings/SettingsScreen.kt` | `ui/settings/SettingsViewModel.kt` | `screen_settings_*` |
| `BrinkRoute.PodcastDetail` | Show card / Search result / Now Playing | `ui/library/PodcastDetailScreen.kt` | `ui/library/PodcastDetailViewModel.kt` | `screen_podcast_detail_*` |
| `BrinkRoute.EpisodeDetail` | Episode row / Now Playing menu | `ui/library/EpisodeDetailScreen.kt` | `ui/library/EpisodeDetailViewModel.kt` | `screen_episode_detail_*` |

## 2. Persistent App Shell & Player Surfaces

| Surface | Owning File(s) | State Owner | Recommended `testTag` |
| --- | --- | --- | --- |
| App Shell & Navigation Host | `ui/BrinkAppShell.kt` | `BrinkAppShell` | `shell_root` |
| Floating Liquid Bottom Dock | `ui/designsystem/liquid/LiquidChrome.kt` | `BrinkAppShell` | `chrome_bottom_dock` |
| Floating Mini-Player Pill | `ui/designsystem/liquid/LiquidChrome.kt` | `NowPlayingViewModel` | `player_mini_pill` |
| Full-Screen Now Playing Sheet | `ui/nowplaying/NowPlayingSheet.kt`, `NowPlayingControls.kt`, `NowPlayingActionButtons.kt` | `NowPlayingViewModel` | `player_full_sheet` |
| Shared Element Transition Keys | `ui/designsystem/liquid/NowPlayingTransitionKeys.kt` | `BrinkAppShell` + `NowPlayingSheet` | `player_artwork_hero` |
| Liquid Glass Pull-to-Refresh | `ui/designsystem/liquid/LiquidGlassPullToRefresh.kt` | `Home`, `Library`, `PodcastDetail` | `refresh_liquid_box` |

## 3. Modal Sheets & Popovers

| Modal / Popover | Owning File(s) | Trigger | Recommended `testTag` |
| --- | --- | --- | --- |
| Up Next Queue Sheet | `ui/nowplaying/NowPlayingModalSheets.kt`, `NowPlayingPanels.kt` | Queue button in Now Playing | `sheet_up_next` |
| Chapters Sheet | `ui/nowplaying/NowPlayingModalSheets.kt`, `NowPlayingPanels.kt` | Chapters item in Now Playing menu | `sheet_chapters` |
| Playback Speed & Audio Effects | `ui/nowplaying/NowPlayingPopovers.kt`, `NowPlayingPanels.kt` | Playback options in Now Playing menu | `popover_speed_effects` |
| Sleep Timer | `ui/nowplaying/NowPlayingPopovers.kt`, `NowPlayingPanels.kt` | Sleep timer in Now Playing menu | `popover_sleep_timer` |
| Show Settings Sheet | `ui/library/ShowSettingsSheet.kt` | Show Settings action on Podcast Detail | `sheet_show_settings` |
| Playlist Create / Rename / Add | `ui/library/PlaylistComponents.kt` | Library playlists tab | `dialog_playlist_*` |
| Transient Status Banner | `ui/library/StatusBannerController.kt` | Repository / ViewModel actions | `banner_status` |

## 4. Core Domain & Runtime State Machines

| Subsystem | Owning File(s) | Key Invariants |
| --- | --- | --- |
| Media3 Playback Engine | `playback/Media3PodcastPlaybackController.kt`, `playback/PodcastPlaybackService.kt` | Single playback state owner; cancellation-safe coroutine calls via `runSuspendCatching` |
| Queue Ordering | `data/repository/DefaultQueueRepository.kt` | Mutex-serialized mutations; contiguous positions; no duplicate episode entries |
| Episode Downloads | `data/repository/DefaultEpisodeRepository.kt`, `data/source/network/PodcastNetworkDataSource.kt` | Atomic temp-file move; no orphaned files on DB failure; double-tap TOCTOU protection |
| RSS Feed & Top Charts | `data/repository/DefaultPodcastRepository.kt`, `data/source/network/PodcastRssParser.kt` | HTTP status checked before XML parse; cancellation never swallowed |
| Local Persistence & Settings | `data/source/local/BrinkDatabase.kt`, `data/repository/DefaultSettingsRepository.kt` | Exported Room schemas; explicit migrations (no destructive table drops) |

## 5. Verification Commands

- Static & guardrails: `bash scripts/verify-runtime.sh --static`
- JVM unit & boundary tests: `bash scripts/verify-runtime.sh --unit`
- Visual regression snapshots: `bash scripts/verify-runtime.sh --snapshots`
- Connected device / emulator + `gfxinfo` jank capture: `bash scripts/verify-runtime.sh --device`
