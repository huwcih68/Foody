# Foody — Modern Food Discovery

## Architecture and implementation

The application remains native Android Java/XML, Material 3, Jetpack Navigation,
ViewModel/SavedStateHandle, LiveData and Room (schema version 4). No new service,
database migration or dependency was introduced. Restaurant publishing, photo
ownership/import, favourite persistence, review persistence and WorkManager reminders
continue through the existing repository.

Existing reusable components retained: `CircularCarouselView`,
`LiquidBottomNavigationView`, `ContributionPreviewView`, photo adapters,
`CelebrationView` and shared photo transitions.

## Changes

- Warm cream surfaces, coral primary colour and separate dark palette. Offline Be
  Vietnam Pro typography, including the bold Foody wordmark.
- Home now observes Room for its featured venue, highest rated venues, discoveries
  and saved venues. Each horizontal collection is bounded to six cards. Category
  filtering drives all collections; the carousel uses circular photos and manual
  interaction rather than continuous autoplay. Empty results are real empty states.
- Featured cover parallax, staggered card entrances, category fade/slide, image
  navigation through the existing shared transition. Shared names are assigned to
  the tapped home photo to avoid duplicate names across collections.
- Search opens Browse with input focus and keyboard. Search focus and press have
  brief motion feedback. Existing query/filter state remains in its ViewModel.
- Larger restaurant imagery, 24dp card corners, cuisine metadata and favourite
  particle feedback. Home cards also show persisted rating counts and averages.
- Edge-to-edge detail cover within the system safe area, parallax, a toolbar that
  gains its surface colour as the cover scrolls away, native directions and sharing.
  Animated five-bar rating distribution uses actual reviews. Long reviews expand
  and collapse with an Android layout transition.
- Review mood copy and colour respond to the selected star count; criteria prompts
  help writing. Star targets distribute across the available width. Existing photo
  selection, spring/sparkle feedback and success-only check/confetti remain intact.
- Add Restaurant is now five steps: essentials; address/contact; photos;
  hours/prices/description; preview/publish. Existing camera, photo ordering,
  validation, draft storage and duplicate handling remain. Draft JSON is versioned
  so old four-step drafts reopen on the equivalent page; no Room schema change.
- `FoodySkeletonView` supplies Home, Browse and Detail loading placeholders. Its
  shimmer stops when hidden or detached and respects system animation settings.
- Motion feedback clears inherited animation delays. Haptics fall back on Android
  versions below API 30. Home preserves horizontal collection offsets on return.

## Validation

Commands:

```powershell
$env:JAVA_HOME='C:/Program Files/Android/Android Studio/jbr'
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:connectedDebugAndroidTest
```

Instrumentation covers publishing with a real imported provider image, draft
recreation, rapid tab navigation, review submission and persisted rating bars,
legacy draft mapping, carousel gestures/filtering/restoration/reduced motion,
photo storage and reminders. `DiscoveryExperienceTest` adds the review flow and
legacy draft regression checks; existing flow tests reflect five steps and the
new dynamic home collections.

APK: `app/build/outputs/apk/debug/app-debug.apk`.
Reports: `app/build/reports/`.

Final verification: debug build and unit tests passed; connected instrumentation
ran 23 tests with zero failures on Pixel 10 Pro XL / Android 17. Lint completed
with zero errors and 147 warnings. A final resource-only fix makes the profile
icon use the theme ink colour in dark mode. The detail toolbar also recalculates
its opacity at pre-draw after restored content is bound, including theme changes
while scrolled. Build, unit tests and lint were rerun after these final fixes.
Manual screenshots inspected Home at 432dp and 360dp widths, plus Detail in light
and dark mode. Evidence is in `artifacts/foody-compact.png`,
`artifacts/foody-dark.png`, `artifacts/foody-detail.png` and
`artifacts/foody-detail-dark.png`. Emulator width/density overrides were restored
to their pre-check values (432px / 160dpi), and night mode returned to light.

## Explicit limits

- This remains a local application. There is no remote API, account avatar,
  social feed, notification inbox or GPS-backed distance data. No invented live
  location, opening status, trending label or personal recommendation score is shown.
- Home ranking is rating based; discoveries use the existing restaurant ID order.
  They are not a machine learning recommendation service.
- Pull-to-refresh is not added: Room already updates the local lists reactively.
- Prices/hours and gallery for contributions continue in the existing detail
  preview; the list summary does not contain those fields. Review photo ordering
  retains existing behaviour; restaurant photo ordering supports drag and cover choice.
- Liquid bottom navigation retains its four functional tabs. Add Restaurant remains
  the working action in Browse, rather than adding an unbound central button.
- Testing on one Android 17 emulator does not establish performance on physical
  low-end devices or compatibility across every Android version. No frame-time or
  memory benchmark is claimed. Existing lint warnings remain (including platform
  ExifInterface, API-qualified resources and translation/style warnings).

## Files

See `UI_UX_FILES.txt` for the complete list of implementation and test files changed
by this upgrade, excluding pre-existing untracked workspace files.
