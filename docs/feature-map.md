# Brink Podcast Android — Feature Map

Shared user-facing vocabulary mapping every route, persistent surface, modal sheet, and core state owner to its source files. Use this map when scoping changes, adding `testTag`s, or verifying runtime flows.

## 1. Top-Level Navigation (`BrinkRoute`) & Onboarding

Defined in `app/src/main/kotlin/com/brink/podcast/navigation/BrinkRoute.kt`.

| Route / Flow | Entry Point | Screen Composable | ViewModel | Recommended `testTag` Prefix |
| --- | --- | --- | --- | --- |
| Onboarding Flow | First-launch pre-shell gate | `ui/onboarding/OnboardingFlowScreen.kt`, `OnboardingComponents.kt`, `OnboardingPickShowsFeed.kt` | `ui/onboarding/OnboardingViewModel.kt` | `onboarding_*` |
| `BrinkRoute.Home` | Bottom dock — Home | `ui/home/HomeScreen.kt`, `HomeHeroCarousel.kt`, `ContinueListeningSection.kt` | `ui/home/HomeViewModel.kt` | `screen_home_*` |
| `BrinkRoute.ContinueListening` | Home — Continue Listening "See all" | `ui/home/ContinueListeningScreen.kt` | `ui/home/HomeViewModel.kt` | `screen_continue_listening_*` |
| `BrinkRoute.Library` | Bottom dock — Library | `ui/library/LibraryScreen.kt`, `LibraryCollectionTiles.kt`, `PlaylistComponents.kt` | `ui/library/LibraryViewModel.kt` | `screen_library_*` |
| `BrinkRoute.Search` | Bottom dock — Search | `ui/search/SearchScreen.kt`, `SearchBarComponents.kt`, `TopChartsComponents.kt` | `ui/search/SearchViewModel.kt` | `screen_search_*` |
| `BrinkRoute.Settings` | Bottom dock — Settings | `ui/settings/SettingsScreen.kt`, `SettingsComponents.kt` | `ui/settings/SettingsViewModel.kt` | `screen_settings` |
| `BrinkRoute.DisplaySettings` | Settings — Display & Liquid Glass | `ui/settings/DisplaySettingsScreen.kt`, `LiquidGlassPreset.kt` | `ui/settings/SettingsViewModel.kt` | `screen_display_settings` |
| `BrinkRoute.PodcastDetail` | Show card / Search result / Now Playing | `ui/library/PodcastDetailScreen.kt`, `PodcastDetailComponents.kt` | `ui/library/PodcastDetailViewModel.kt` | `screen_podcast_detail_*` |
| `BrinkRoute.EpisodeDetail` | Episode row / Hero card / Now Playing menu | `ui/library/EpisodeDetailScreen.kt`, `EpisodeDetailTopBar.kt` | `ui/library/EpisodeDetailViewModel.kt` | `screen_episode_detail_*` |

## 2. Persistent App Shell & Player Surfaces

| Surface | Owning File(s) | State Owner | Recommended `testTag` |
| --- | --- | --- | --- |
| App Shell & Navigation Host | `ui/BrinkAppShell.kt`, `ui/BrinkNavTransitions.kt` | `BrinkAppShell` | `shell_root` |
| Floating Liquid Bottom Dock | `ui/designsystem/liquid/LiquidBottomDock.kt`, `LiquidChrome.kt` | `BrinkAppShell` | `chrome_bottom_dock` |
| Floating Mini-Player Pill | `ui/designsystem/liquid/LiquidMiniPlayer.kt`, `LiquidChrome.kt` | `NowPlayingViewModel` | `player_mini_pill` |
| Full-Screen Now Playing Sheet | `ui/nowplaying/NowPlayingSheet.kt`, `NowPlayingControls.kt`, `NowPlayingActionButtons.kt` | `NowPlayingViewModel` | `player_full_sheet` |
| Shared Element Transition Keys | `ui/designsystem/liquid/NowPlayingTransitionKeys.kt`, `HeroEpisodeTransitionKeys.kt` | `BrinkAppShell` + `NowPlayingSheet` | `player_artwork_hero` |
| Liquid Glass Pull-to-Refresh | `ui/designsystem/liquid/LiquidGlassPullToRefresh.kt` | `Home`, `Library`, `PodcastDetail` | `refresh_liquid_box` |

## 3. Modal Sheets & Popovers

| Modal / Popover | Owning File(s) | Trigger | Recommended `testTag` |
| --- | --- | --- | --- |
| Up Next Queue Sheet | `ui/nowplaying/NowPlayingModalSheets.kt`, `NowPlayingPanels.kt` | Queue button in Now Playing | `sheet_up_next` |
| Chapters & Bookmarks Sheet | `ui/nowplaying/NowPlayingModalSheets.kt`, `NowPlayingPanels.kt` | Chapters item in Now Playing menu | `sheet_chapters` |
| Playback Speed & Audio Effects Sheet | `ui/nowplaying/PlaybackEffectsSheet.kt`, `NowPlayingModalSheets.kt` | Speed button (`player_speed_button`) in Now Playing | `playback_effects_*` |
| Sleep Timer Popover | `ui/nowplaying/NowPlayingPopovers.kt`, `NowPlayingPanels.kt` | Sleep timer item in Now Playing menu | `popover_sleep_timer` |
| Show Settings Sheet | `ui/library/ShowSettingsSheet.kt` | Show Settings gear on Podcast Detail | `sheet_show_settings` |
| Playlist Create / Rename / Add | `ui/library/PlaylistComponents.kt` | Library playlists & Episode Detail overflow | `dialog_playlist_*` |
| Transient Status Banner | `ui/library/StatusBannerController.kt` | `PodcastDetail`, `EpisodeDetail`, `Search` ViewModels | `banner_status` |

## 4. Core Domain & Runtime State Machines

| Subsystem | Owning File(s) | Key Invariants |
| --- | --- | --- |
| Media3 Playback Engine | `playback/Media3PodcastPlaybackController.kt`, `playback/PodcastPlaybackService.kt` | Single playback state owner; `@IoDispatcher` local-file check; cancellation-safe coroutine calls via `runSuspendCatching` |
| Queue Ordering | `data/repository/DefaultQueueRepository.kt` | Mutex-serialized mutations; contiguous positions; atomic `clearQueueExcept`; no duplicate episode entries |
| Episode Downloads | `data/repository/DefaultEpisodeRepository.kt`, `ui/library/EpisodeDownloadCoordinator.kt`, `data/source/network/PodcastNetworkDataSource.kt` | Atomic `Files.move` commit; no orphaned `.part` files; shared download toggle coordinator |
| RSS Feed & Top Charts | `data/repository/DefaultPodcastRepository.kt`, `data/source/network/NetworkProviders.kt`, `PodcastRssParser.kt` | 20MB OkHttp disk cache; idempotent GET retry; bounded concurrent `refreshAllPodcasts`; TTL in-memory caches; typed JSON DTOs |
| Local Persistence & Settings | `data/source/local/BrinkDatabase.kt`, `Entities.kt`, `data/repository/DefaultSettingsRepository.kt` | Room v1 with exported schema (`1.json`), zero migrations, zero destructive drops |

## 5. Verification Commands

- Static & guardrails: `bash scripts/verify-runtime.sh --static`
- JVM unit & boundary tests: `bash scripts/verify-runtime.sh --unit`
- Visual regression snapshots: `bash scripts/verify-runtime.sh --snapshots`
- Connected device / emulator + `gfxinfo` jank capture: `bash scripts/verify-runtime.sh --device`
