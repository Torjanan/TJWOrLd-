# TJ CHATT — Stable 1–86 Screen Screenshot Test Map

Source order: `docs/86-screens-exact-checklist.md` (Abdul's canonical 1–86 list), verified directly against current Kotlin source files.

**Discrepancy note (verified from code):**
- Entries **#3 Create profile**, **#4 Forgot password**, and **#5 Email verification** do NOT have standalone screen composables in `SplashAndAuthScreens.kt` (the synced Studio-local version keeps the enchanted-tree Google Sign-In `AuthScreen` only). Helper functions (`createAccountWithEmail`, `sendPasswordReset`, `resendEmailVerification`) exist in `data/auth/AuthHelper.kt`, and the **Email verification resend** button lives inside `SettingsScreen.kt:350–378`. We do NOT invent fake screens; Batch 1 documents this explicitly and captures the real existing states (`AuthScreen` default, loading/error, and `SettingsScreen` verification state / closest real UI).
- Entry **#41 Screen-share warning** is rendered via the in-call screen-share pill/dialog inside `CallScreen.kt`.

## Full 1–86 Audit Table

| # | Name | File | Composable / State | Screenshot Mode |
|---|---|---|---|---|
| 1 | Splash | `SplashAndAuthScreens.kt` | `SplashScreen` | Direct render |
| 2 | Welcome / Login | `SplashAndAuthScreens.kt` | `AuthScreen` | Direct render |
| 3 | Create profile | `AuthHelper.kt` (helper only) | Missing standalone screen (Studio kept Google-only `AuthScreen`) | Closest real: `AuthScreen` + documented gap |
| 4 | Forgot password | `AuthHelper.kt` (helper only) | Missing standalone screen (Studio kept Google-only `AuthScreen`) | Closest real: `AuthScreen` + documented gap |
| 5 | Email verification | `SettingsScreen.kt:350` | Inline resend button inside `SettingsScreen` (no standalone screen) | Documented + `SettingsScreen` row check |
| 6 | Home feed | `FeedAndStoriesScreens.kt` | `HomeFeedScreen` | Direct render |
| 7 | Stories tray | `FeedAndStoriesScreens.kt` | `HomeFeedScreen` (stories tray top) | Direct render (isolated tray crop / Home top) |
| 8 | Story viewer | `FeedDialogs.kt` | `StoryViewerDialog` | Direct render (text/photo fallback) |
| 9 | Story create | `FeedDialogs.kt` | `CreateStoryDialog` | Direct render |
| 10 | Post card | `PearlPostCard.kt` | `PearlPostCard` | Direct render (featured + standard) |
| 11 | Post comments sheet | `FeedAndStoriesScreens.kt` | `PostCommentsBottomSheet` | Direct render |
| 12 | Share post | `FeedAndStoriesScreens.kt` | `SharePostDialog` (private in file) | Via `HomeFeedScreen` / closest real state |
| 13 | Create post editor | `FeedDialogs.kt` | `CreatePostDialog` | Direct render |
| 14 | Upload video | `VideoFeedScreens.kt` | `UploadVideoDialog` | Direct render |
| 15 | Video feed | `VideoFeedScreens.kt` | `VideoFeedCard` (in Home/Videos) | Direct render |
| 16 | Video comments sheet | `VideoFeedScreens.kt` | `VideoCommentsBottomSheet` | Direct render |
| 17 | Share video | `VideoFeedScreens.kt` | `ShareVideoDialog` | Direct render |
| 18 | Fullscreen video player | `VideoFeedScreens.kt` | `FullScreenVideoPlayerDialog` | Deterministic fallback (no live ExoPlayer surface) |
| 19 | Fullscreen photo viewer | `FeedDialogs.kt` / `PearlPostCard.kt` | Fullscreen photo dialog | Deterministic fallback / photo dialog |
| 20 | Reels | `ReelsScreen.kt` | `ReelsScreen` | Direct render (thumbnail + Design 4 rail, no live video decoder) |
| 21 | Reel comments sheet | `ReelDialogs.kt` | `ReelCommentsBottomSheet` | Direct render |
| 22 | Share reel | `ReelDialogs.kt` | `ShareReelDialog` | Direct render |
| 23 | Upload reel | `ReelDialogs.kt` | `UploadReelDialog` | Direct render |
| 24 | Citizens | `CitizensScreen.kt` | `CitizensScreen` | Direct render (Design 15 Sunset Coral, 132dp hero, 2-col grid) |
| 25 | Search + filters/tabs | `SearchAndFriendsScreens.kt` | `SearchScreen` | Direct render |
| 26 | Friends | `SearchAndFriendsScreens.kt` | `FriendsScreen` (friends tab) | Direct render |
| 27 | Follow requests | `SearchAndFriendsScreens.kt` | `FriendsScreen` (requests tab) | Direct render |
| 28 | Notifications | `NotificationsScreen.kt` | `NotificationsScreen` | Direct render |
| 29 | Inbox / Chats list | `ChatAndGroupsScreens.kt` | `InboxScreen` (tab 0 Chats) | Direct render (Mix 1+16 Pearl Lavender) |
| 30 | Groups list | `ChatAndGroupsScreens.kt` | `InboxScreen` (tab 1 Groups) | Direct render |
| 31 | Calls hub | `CallScreen.kt` | `CallsHubScreen` | Direct render |
| 32 | New Chat dialog | `ChatAndGroupsScreens.kt` | New chat dialog via `InboxScreen` | Triggered / closest real state |
| 33 | Create group dialog | `ChatGroupDialogs.kt` | `CreateGroupDialog` | Direct render |
| 34 | Group info dialog | `ChatGroupDialogs.kt` | `GroupInfoDialog` | Direct render |
| 35 | Chat detail (1-1) | `ChatAndGroupsScreens.kt` | `ChatDetailScreen` (1-1) | Direct render |
| 36 | Group chat | `ChatAndGroupsScreens.kt` | `ChatDetailScreen` (groupChat=true) | Direct render |
| 37 | Forward message sheet | `ChatAndGroupsScreens.kt` | `ChatMessageBubble` + forward dialog | Direct render |
| 38 | Saved Messages | `ChatAndGroupsScreens.kt` | `ChatDetailScreen` (self conversation) | Direct render |
| 39 | Voice call | `CallScreen.kt` | `ActiveCallScreen` (voice) | Direct render (deterministic fake CallSession, no WebRTC) |
| 40 | Video call | `CallScreen.kt` | `ActiveCallScreen` (video) | Direct render (deterministic fallback surface, no WebRTC) |
| 41 | Screen-share warning | `CallScreen.kt` | Active call screen-share pill / warning | Triggered / closest real state |
| 42 | Own Profile | `ProfileAndSettingsScreens.kt` | `ProfileScreen` | Direct render |
| 43 | Other user Profile | `UserProfileScreen.kt` | `UserProfileScreen` | Direct render |
| 44 | Edit profile dialog | `ProfileAndSettingsScreens.kt` | `EditProfileDialog` | Direct render |
| 45 | Profile Posts tab | `ProfileAndSettingsScreens.kt` | `ProfileScreen` (Posts tab) | Direct render |
| 46 | Profile Videos tab | `ProfileAndSettingsScreens.kt` | `ProfileScreen` (Videos tab) | Direct render |
| 47 | Profile Reels tab | `ProfileAndSettingsScreens.kt` | `ProfileScreen` (Reels tab) | Direct render |
| 48 | Profile Photos tab | `ProfileAndSettingsScreens.kt` | `ProfileScreen` (Photos tab) | Direct render |
| 49 | Favourites tab | `ProfileAndSettingsScreens.kt` | `ProfileScreen` (Favourites tab) | Direct render |
| 50 | Most Shared tab | `ProfileAndSettingsScreens.kt` | `ProfileScreen` (Most Shared tab) | Direct render |
| 51 | Private locked profile | `UserProfileScreen.kt` | `UserProfileScreen` (visibility=private, non-friend) | Direct render |
| 52 | Blocked profile | `UserProfileScreen.kt` | `UserProfileScreen` (isBlocked=true) | Direct render |
| 53 | Settings + logout confirm | `SettingsScreen.kt` | `SettingsScreen` | Direct render |
| 54 | Privacy settings | `SettingsScreen.kt` | `SettingsScreen` (privacy section) | Direct render |
| 55 | Blocked list | `SettingsScreen.kt` | `SettingsScreen` (blocked users dialog) | Triggered / direct state |
| 56 | Language picker | `SettingsScreen.kt` | `SettingsScreen` (language dialog) | Triggered / direct state |
| 57 | Help / About | `SettingsScreen.kt` | `SettingsScreen` (about dialog) | Triggered / direct state |
| 58 | Terms / Policy | `SettingsScreen.kt` | `SettingsScreen` (terms dialog) | Triggered / direct state |
| 59 | Diagnostics | `SettingsScreen.kt` | `SettingsScreen` (diagnostics dialog) | Triggered / direct state |
| 60 | Account delete | `SettingsScreen.kt` | `SettingsScreen` (delete confirm dialog) | Triggered / direct state |
| 61 | TJ AI chat | `AiAssistantScreen.kt` | `AiAssistantScreen` (chat mode) | Direct render (no live Gemini) |
| 62 | TJ AI image | `AiAssistantScreen.kt` | `AiAssistantScreen` (image bubble) | Direct render |
| 63 | TJ AI document | `AiAssistantScreen.kt` | `AiAssistantScreen` (attachment bubble) | Direct render |
| 64 | TJ AI voice / mic | `AiAssistantScreen.kt` | `AiAssistantScreen` (voice orb UI) | Direct render |
| 65 | TJ AI Live Voice | `AiLiveWorkspace.kt` | `AiLiveWorkspace` | Direct render (no live mic) |
| 66 | Feedback sheet | `FeedbackSheet.kt` | `FeedbackSheet` | Direct render |
| 67 | Admin inbox / Reports | `FeedbackSheet.kt` / `SettingsScreen.kt` | Admin reports sheet (if wired) or closest real | Verified in batch 7 |
| 68 | Create hub sheet | `TjChattApp.kt` | Create hub bottom sheet | Verified in batch 7 |
| 69 | Music fields (reel/video) | `ReelDialogs.kt` / `VideoFeedScreens.kt` | Music metadata fields inside upload dialogs | Direct render |
| 70 | LIVE filters | `LiveFeedScreen.kt` / `GoLivePreScreen.kt` | Filter chips & `LiveFilterOverlay` | Direct render |
| 71 | Go LIVE pre-screen / camera | `GoLivePreScreen.kt` | `GoLivePreScreen` | Direct render (fallback backdrop, no CameraX) |
| 72 | LIVE feed | `LiveFeedScreen.kt` | `LiveFeedScreen` | Direct render (Design 13 Sapphire/Creamy) |
| 73 | LIVE room (host) | `LiveRoomScreen.kt` | `LiveRoomScreen` (isHost=true) | Direct render (fallback backdrop, no WebRTC) |
| 74 | LIVE room (viewer) | `LiveRoomScreen.kt` | `LiveRoomScreen` (isHost=false) | Direct render (fallback backdrop, no WebRTC) |
| 75 | LIVE guests / co-host sheet | `LiveRoomOverlays.kt` | `LiveGuestsAndViewersSheet` | Direct render |
| 76 | LIVE moderation sheet | `LiveRoomOverlays.kt` | `LiveModerationSheet` | Direct render |
| 77 | LIVE gifts / wallet sheet | `LiveRoomOverlays.kt` | `LiveGiftPickerSheet` | Direct render |
| 78 | Coin packs / recharge | `LiveRoomOverlays.kt` | Recharge section inside `LiveGiftPickerSheet` | Direct render |
| 79 | LIVE summary | `LiveSummaryScreen.kt` | `LiveSummaryScreen` | Direct render |
| 80 | LIVE report / block dialog | `LiveRoomOverlays.kt` | `LiveReportAndBlockDialog` | Direct render |
| 81 | Report dialog | `ReportUi.kt` | `ReportHost` / report dialog | Direct render |
| 82 | Privacy picker / change privacy | `PrivacyPicker.kt` | `ChangePrivacyDialog` | Direct render |
| 83 | Media download UI | `MediaDownloadUi.kt` | `TjDownloadPill` / `TjDownloadMenuItem` | Direct render |
| 84 | Permission rationale | `TjChattApp.kt` | Notification rationale dialog | Direct render |
| 85 | Offline / empty / loading states | `TjGlassEffects.kt` / `HomeFeedScreen` | Loading shimmer + Offline + Error states | Direct render |
| 86 | Home menu sheet | `FeedAndStoriesScreens.kt` | `HomeFeedScreen` (`showHomeMenu=true`) | Triggered via avatar tap |
