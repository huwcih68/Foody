from pathlib import Path
p=Path('app/src/main/java/vn/edu/course/foody/ui/BrowseFragment.java');s=p.read_text();a=s.index('    @Override public void onCreate(');b=s.index('    @Override\n    public void onViewCreated',a);s=s[:a]+s[b:];a=s.index('            if (photo.getVisibility()');b=s.index('\n        }, (restaurant, complete)',a);s=s[:a]+'''            navigation.navigate(R.id.openDetail, arguments);'''+s[b:];s=s.replace('boolean returning = entered && FoodyMotion.enabled(view.getContext());','boolean returning = false;');p.write_text(s)
p=Path('app/src/main/java/vn/edu/course/foody/ui/DetailFragment.java');s=p.read_text();a=s.index('        if (FoodyMotion.enabled(requireContext())) {');b=s.index('        if (requireArguments().getBoolean',a);s=s[:a]+s[b:];p.write_text(s)
root=Path('app/src/main/res/anim');root.mkdir(exist_ok=True)
for name,start,end in [('restaurant_in','100%','0%'),('restaurant_out','0%','-22%'),('restaurant_back_in','-22%','0%'),('restaurant_back_out','0%','100%')]:
 (root/(name+'.xml')).write_text(f'<translate xmlns:android="http://schemas.android.com/apk/res/android" android:fromXDelta="{start}" android:toXDelta="{end}" android:duration="340" android:interpolator="@android:interpolator/fast_out_slow_in" />')
p=Path('app/src/main/res/navigation/foody_nav.xml');s=p.read_text().replace('<action android:id="@+id/openDetail" app:destination="@id/detailFragment" />','''<action android:id="@+id/openDetail" app:destination="@id/detailFragment"
            app:enterAnim="@anim/restaurant_in" app:exitAnim="@anim/restaurant_out"
            app:popEnterAnim="@anim/restaurant_back_in" app:popExitAnim="@anim/restaurant_back_out" />''');p.write_text(s)
Path('app/src/main/java/vn/edu/course/foody/ui/RestaurantSlide.java').unlink()
# Align the glass to the actual chip touch bounds, including top inset.
p=Path('app/src/main/java/vn/edu/course/foody/ui/LiquidFilterIndicator.java');s=p.read_text().replace('path.addRoundRect(l,4*d,r,getHeight()-13*d,24*d,24*d,Path.Direction.CW);','path.addRoundRect(l,8*d,r,56*d,24*d,24*d,Path.Direction.CW);');p.write_text(s)
