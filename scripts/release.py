from pathlib import Path
p=Path('app/src/main/java/vn/edu/course/foody/ui/FoodyMotion.java');s=p.read_text().replace('    static void press(View view) {','    static void press(View view) {\n        if (view instanceof GlassImageButton) return;');p.write_text(s)
p=Path('app/src/main/java/vn/edu/course/foody/ui/GlassBackdrop.java');s=p.read_text().replace('    private RenderNode node;','    private RenderNode node;\n    private int nodeWidth, nodeHeight;');s=s.replace('        if (node == null) {','''        if (node != null && (nodeWidth != glass.getWidth() || nodeHeight != glass.getHeight())) {
            node.discardDisplayList();node=null;
        }
        if (node == null) {
            nodeWidth=glass.getWidth();nodeHeight=glass.getHeight();''');p.write_text(s)
p=Path('app/src/main/java/vn/edu/course/foody/FoodyApplication.java');s=p.read_text().replace('.detectNetwork().penaltyLog().build()', '.detectDiskReads().detectDiskWrites().detectNetwork().penaltyLog().build()');p.write_text(s)
p=Path('app/build.gradle.kts');s=p.read_text(); a=s.index('    buildTypes {');s=s[:a]+'''    val releaseStore = providers.environmentVariable("FOODY_KEYSTORE")
    signingConfigs {
        if (releaseStore.isPresent) create("upload") {
            storeFile = file(releaseStore.get())
            storePassword = providers.environmentVariable("FOODY_STORE_PASSWORD").get()
            keyAlias = providers.environmentVariable("FOODY_KEY_ALIAS").get()
            keyPassword = providers.environmentVariable("FOODY_KEY_PASSWORD").get()
        }
    }
'''+s[a:];s=s.replace('        release {','        release {\n            if (releaseStore.isPresent) signingConfig = signingConfigs.getByName("upload")');p.write_text(s)
# Restore legacy font family file untouched; no UI references it now.
import subprocess
p=Path('app/src/main/res/font/be_vietnam_pro.xml');p.write_bytes(subprocess.check_output(['git','show','HEAD:'+p.as_posix()]))
