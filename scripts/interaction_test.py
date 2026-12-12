from pathlib import Path
p=Path('app/src/androidTest/java/vn/edu/course/foody/VisualSmokeTest.java');s=p.read_text();s=s.replace('await(scenario,a->a.findViewById(R.id.restaurantList)!=null);capture("back");','''await(scenario,a->a.findViewById(R.id.restaurantList)!=null);capture("back");
            scenario.onActivity(a->{androidx.recyclerview.widget.RecyclerView l=a.findViewById(R.id.restaurantList);l.getChildAt(0).findViewById(R.id.rowFavorite).performClick();});
            await(scenario,a->{androidx.recyclerview.widget.RecyclerView l=a.findViewById(R.id.restaurantList);return l.getChildCount()>0 && l.getChildAt(0).findViewById(R.id.rowFavorite).isSelected();});
            scenario.onActivity(a->a.openBrowse("SAVED"));
            await(scenario,a->{androidx.recyclerview.widget.RecyclerView l=a.findViewById(R.id.restaurantList);return l!=null && l.getChildCount()>0;});capture("saved");
            scenario.onActivity(a->{vn.edu.course.foody.ui.LiquidBottomNavigationView bar=a.findViewById(R.id.bottomNav);
                bar.setSelectedItemId(R.id.tabHome);bar.setSelectedItemId(R.id.tabProfile);bar.setSelectedItemId(R.id.tabBrowse);bar.setSelectedItemId(R.id.tabSaved);});
            scenario.onActivity(a->{androidx.recyclerview.widget.RecyclerView l=a.findViewById(R.id.restaurantList);l.getChildAt(0).findViewById(R.id.rowFavorite).performClick();});
            await(scenario,a->a.findViewById(R.id.empty).getVisibility()==View.VISIBLE);
            scenario.onActivity(a->a.openBrowse("ALL"));
            scenario.onActivity(a->androidx.appcompat.app.AppCompatDelegate.setDefaultNightMode(androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_NO));
            await(scenario,a->{androidx.recyclerview.widget.RecyclerView l=a.findViewById(R.id.restaurantList);return l!=null && l.getChildCount()>0;});capture("light");
            scenario.onActivity(a->androidx.appcompat.app.AppCompatDelegate.setDefaultNightMode(androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_YES));
            await(scenario,a->{androidx.recyclerview.widget.RecyclerView l=a.findViewById(R.id.restaurantList);return l!=null && l.getChildCount()>0;});capture("dark");
            scenario.onActivity(a->androidx.appcompat.app.AppCompatDelegate.setDefaultNightMode(androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM));''');p.write_text(s)
for p in Path('app/src/main/java').rglob('*.java'):
 s=p.read_text();n='\n'.join(x.rstrip() for x in s.splitlines()).rstrip()+'\n';
 if n!=s:p.write_text(n)
# Downsampled capture is also clipped, allowing ViewGroups to skip offscreen children.
p=Path('app/src/main/java/vn/edu/course/foody/ui/GlassBackdrop.java');s=p.read_text().replace('        capturing = true;','        capture.clipRect(glassPosition[0]-sourcePosition[0],glassPosition[1]-sourcePosition[1],glassPosition[0]-sourcePosition[0]+glass.getWidth(),glassPosition[1]-sourcePosition[1]+glass.getHeight());\n        capturing = true;');p.write_text(s)
