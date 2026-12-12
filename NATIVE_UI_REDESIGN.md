# Foody native UI redesign

Implemented in Java and Android XML. No HTML, CSS, JavaScript, WebView, Kotlin migration or Compose was introduced. Existing repository/ViewModel/navigation architecture and business rules were retained. The repository already contained substantial uncommitted UI and application changes at the start; these were preserved, not treated as newly authored work.

## Design

Foody is a Vietnamese restaurant discovery and saved-place app. Direction: warm, editorial, tactile. Real existing food photography carries color; warm paper/ink neutrals and a restrained terracotta accent keep chrome quiet. Existing Lora font files are retained throughout, with quieter regular-weight hierarchy, sentence-case labels, aligned 48dp+ controls and consistent spacing. Lora covers Vietnamese letters used in the app; the dong currency sign uses Android fallback.

Light and dark semantic color tokens now live in values/colors.xml and values-night/colors.xml. Legacy figma color names alias those tokens to preserve wiring. Styles no longer duplicate color declarations. Material theme secondary, surface variant and outline variant use the same palette. The light primary/on-primary pair measures 5.22:1; secondary text measures 5.59:1 in light and 8.83:1 in dark. The selected light filter label was corrected to accent ink rather than white on a pale indicator.

Liquid Glass remains localized to existing navigation and floating controls, with a theme-aware drawable fallback. GlassBackdrop now shares one downsampled scene across visible glass controls per capture interval, avoiding separate full fragment draws per button. It retains weak ownership of the source View and existing attach/detach handling. Existing spring navigation, touch feedback and shared-photo transitions are retained. Common press/entrance easing is consistent; home parallax and repeated card entrances were removed. Android animator-disable support is retained.

The home, browse, detail, profile, review and submission layouts share corrected spacing and palette. View IDs, actions and form fields were kept. Tablet navigation dimensions are resource-qualified; existing scroll containers accommodate smaller screens and enlarged text. No layout tree or route was deleted.

## Evidence

- `artifacts/native-upgrade/before.png`: emulator screenshot of the baseline APK built before source edits.
- `artifacts/native-upgrade/final/`: settled screenshots after the shared capture optimization: home, browse, empty, detail, saved, profile, dark profile, dark browse and light browse.
- `artifacts/native-upgrade/small/`: 320 x 720 at density 160, font scale 1.3.
- `artifacts/native-upgrade/tablet/`: 800 x 1280 at density 160.
- `artifacts/native-upgrade/comparison.jpg`: before/after/light/dark/small/tablet contact sheet.
- Final APK: `app/build/outputs/apk/debug/app-debug.apk`.

## Validation

`gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug` succeeds. Unit tests: 14, failures: 0. Lint: 0 errors, 163 warnings; this is not a warning-free codebase. Reports are under app/build/reports.

NativeDesignAcceptanceTest exercises real navigation, Room-backed search/empty/clear, favorite state, detail/back, saved destinations, profile and persisted theme recreation. It waits for transitions to settle before capturing. It passed on phone, small screen with enlarged type, tablet, and once more on the final shared-backdrop implementation. These are sampled functional checks, not exhaustive coverage. DiscoveryExperienceTest also passed its two tests, including review submission and draft recreation.

Two pre-existing harnesses still failed and were not rewritten to hide failures:

- VisualSmokeTest changes default night mode without updating FoodyPreferences; MainActivity recreation reapplies the persisted theme. It fails waiting at line 51. The new acceptance test uses the real persisted theme path successfully.
- BrowseDetailEspressoTest leaves its browse-only idling resource registered during navigation to detail; the resource requires a now-absent list and times out after the click. Real detail/back navigation passes the new acceptance test.

## Performance and limitations

The emulator at native 1344 x 2992 recorded 37 frames, 33 janky (89.19%), median 113ms before the shared-scene optimization. A later run of the optimized implementation at 432 x 960 recorded 61 frames, 30 janky (49.18%), median 25ms, p90 36ms and zero missed vsync events. Resolution and workload differ, so these numbers are not a controlled before/after benchmark and do not prove a speedup. The latter still misses frame deadlines: 60fps is not certified. See gfxinfo.txt and gfxinfo-normal.txt. Physical-device profiling remains necessary; older API optical fallback and every possible form/device combination were not exercised.

A same-model reviewer checked code and settled light/dark, small and tablet screenshots, found the filter contrast/capture problems, and confirmed their fixes. This is not independent-model certification. Browser-specific Hallmark/Taste linters and 100x website gates are inapplicable to native XML; no browser gate pass or completed standard 100x pipeline is claimed.

## Skill adaptation and credit

100x supplied evidence and review discipline; Hallmark supplied a product-specific direction, semantic tokens and preserved wiring; design-taste-frontend supplied composition, consistent edges and restrained interactions; Unslop supplied the spacing/color/type/motion redline order. Web-specific markup and scripts were replaced with Android resources, Canvas, Material Components, ViewPropertyAnimator/ValueAnimator and emulator checks.

Unslop adaptation credit: Damir Sokolovsky, @heydamir, https://heydamir.design/unslop, licensed CC BY 4.0. Liquid Glass was explicitly requested and therefore takes precedence over the skill's default avoidance of decorative glass.

Changes remain uncommitted to avoid bundling pre-existing user edits into an automated commit.

## Photo opening interaction update

The current home and browse entry uses RestaurantPhotoReveal: an activity-owned transient native Canvas overlay retains the thumbnail window coordinates across fragment replacement. The image expands into the detail cover over about 400ms; the information and bottom action slide up with a delayed, overlapping second phase, completing in 560ms. This replaces the old horizontal browse navigation animation and platform shared-element opening. One half-resolution background snapshot is released after completion, timeout or view destruction; reduced-motion users navigate directly. XML detailInfo groups the existing detail fields without changing their IDs or handlers. Opening video: artifacts/native-upgrade/photo-reveal/home.mp4. Build/unit/lint and three native instrumentation tests were rerun; this is sampled validation, not an FPS certification.
