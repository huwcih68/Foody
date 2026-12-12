from pathlib import Path
p=Path('app/src/androidTest/java/vn/edu/course/foody/VisualSmokeTest.java');s=p.read_text().replace('        try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)) {','''        // MIUI permits the developer shell to foreground the target, while blocking background
        // activity launches from instrumentation. This changes no device security setting.
        try(android.os.ParcelFileDescriptor fd=InstrumentationRegistry.getInstrumentation().getUiAutomation()
                .executeShellCommand("am start -W -n vn.edu.course.foody/.MainActivity")) {
            try(java.io.FileInputStream in=new java.io.FileInputStream(fd.getFileDescriptor())) {
                byte[] bytes=new byte[1024]; while(in.read(bytes)!=-1) { }
            }
        }
        try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)) {''');p.write_text(s)
