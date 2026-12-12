from pathlib import Path
p=Path('app/src/main/java/vn/edu/course/foody/ui/RestaurantPresentation.java');s=p.read_text().replace('image.setImageResource(resource);','if (resource != 0) RestaurantPhotos.load(image, resource);\n        else image.setImageDrawable(null);');p.write_text(s)
p=Path('app/src/main/java/vn/edu/course/foody/ui/DetailFragment.java');s=p.read_text().replace('super.onCreate(savedState);','''super.onCreate(savedState);
        if (FoodyMotion.enabled(requireContext())) {
            setEnterTransition(new RestaurantSlide(1));
            setReturnTransition(new RestaurantSlide(1));
            setAllowEnterTransitionOverlap(true);
        }''');p.write_text(s)
p=Path('app/src/main/java/vn/edu/course/foody/ui/BrowseFragment.java');s=p.read_text().replace('    @Override\n    public void onViewCreated','''    @Override public void onCreate(Bundle savedState) {
        super.onCreate(savedState);
        if (FoodyMotion.enabled(requireContext())) {
            setExitTransition(new RestaurantSlide(-.22f));
            setReenterTransition(new RestaurantSlide(-.22f));
        }
    }
    @Override
    public void onViewCreated''');p.write_text(s)
p=Path('app/src/main/java/vn/edu/course/foody/ui/FoodyMotion.java');s=p.read_text().replace('static final long HERO = 480L','static final long HERO = 340L');p.write_text(s)
p=Path('app/src/main/java/vn/edu/course/foody/FoodyApplication.java');s=p.read_text().replace('        preferences = new FoodyPreferences(this);','''        if (BuildConfig.DEBUG) {
            android.os.StrictMode.setThreadPolicy(new android.os.StrictMode.ThreadPolicy.Builder()
                    .detectNetwork().penaltyLog().build());
            android.os.StrictMode.setVmPolicy(new android.os.StrictMode.VmPolicy.Builder()
                    .detectActivityLeaks().detectLeakedClosableObjects().penaltyLog().build());
        }
        preferences = new FoodyPreferences(this);''');p.write_text(s)
p=Path('app/build.gradle.kts');s=p.read_text().replace('versionCode = 1','versionCode = 2').replace('versionName = "1.0"','versionName = "1.1.0"');a=s.index('            optimization {');b=s.index('\n        }',a);s=s[:a]+'''            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")'''+s[b:];s=s.replace('    testImplementation(libs.junit)','''    testImplementation(libs.junit)
    testImplementation("androidx.arch.core:core-testing:2.2.0")
    testImplementation("org.mockito:mockito-core:5.21.0")
    androidTestImplementation("androidx.test.espresso:espresso-contrib:3.7.0")''');p.write_text(s)
Path('app/proguard-rules.pro').write_text('# Room, Navigation, WorkManager and Maps supply their own consumer rules.\n# Preserve source line numbers for retrace without broad package keep rules.\n-keepattributes SourceFile,LineNumberTable\n')
