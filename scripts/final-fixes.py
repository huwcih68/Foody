from pathlib import Path
p=Path('app/src/main/java/vn/edu/course/foody/ui/GlassImageButton.java');s=p.read_text().replace('private float lightX = .3f, lightY = .15f;','private float lightX = .3f, lightY = .15f;\n    private RadialGradient reflection;\n    private final Matrix lightMatrix = new Matrix();');s=s.replace('paint.setShader(new RadialGradient(w*lightX,h*lightY,Math.max(w,h),0x90ffffff,0x00ffffff,Shader.TileMode.CLAMP));','if (reflection == null) reflection = new RadialGradient(0,0,Math.max(w,h),0x90ffffff,0x00ffffff,Shader.TileMode.CLAMP);\n        lightMatrix.setTranslate(w*lightX,h*lightY);reflection.setLocalMatrix(lightMatrix);paint.setShader(reflection);');s=s.replace('    @Override protected void onAttachedToWindow()', '    @Override public boolean performClick() { return super.performClick(); }\n    @Override protected void onSizeChanged(int w,int h,int ow,int oh){super.onSizeChanged(w,h,ow,oh);reflection=null;}\n    @Override protected void onAttachedToWindow()');p.write_text(s)
p=Path('app/src/main/java/vn/edu/course/foody/ui/FoodySkeletonView.java');s=p.read_text().replace('    private float phase;','    private float phase;\n    private LinearGradient gradient;\n    private final Matrix shimmerMatrix = new Matrix();');a=s.index('            paint.setShader(new LinearGradient');b=s.index('\n        }',a);s=s[:a]+'''            shimmerMatrix.setTranslate(x,0); gradient.setLocalMatrix(shimmerMatrix);paint.setShader(gradient);'''+s[b:];s=s.replace('    private void sync()', '''    @Override protected void onSizeChanged(int w,int h,int ow,int oh) {
        super.onSizeChanged(w,h,ow,oh);
        gradient=new LinearGradient(-w/2f,0,w/2f,0,new int[]{getContext().getColor(R.color.foody_line),getContext().getColor(R.color.foody_background),getContext().getColor(R.color.foody_line)},null,Shader.TileMode.CLAMP);
    }
    private void sync()''');p.write_text(s)
# Explicit depth references survive resource shrinking. Keep sharp captions from the original texture.
p=Path('app/src/main/java/vn/edu/course/foody/ui/CircularCarouselView.java');s=p.read_text();s=s.replace('String name = getResources().getResourceEntryName(item.image);\n                int blurredId = getResources().getIdentifier(name + "_depth", "drawable", getContext().getPackageName());','''int blurredId = 0;
                if(item.image==R.drawable.category_cutout_local) blurredId=R.drawable.category_cutout_local_depth;
                else if(item.image==R.drawable.category_cutout_fast) blurredId=R.drawable.category_cutout_fast_depth;
                else if(item.image==R.drawable.category_cutout_drink) blurredId=R.drawable.category_cutout_drink_depth;
                else if(item.image==R.drawable.category_cutout_breakfast) blurredId=R.drawable.category_cutout_breakfast_depth;
                else if(item.image==R.drawable.category_cutout_lunch) blurredId=R.drawable.category_cutout_lunch_depth;
                else if(item.image==R.drawable.category_cutout_dinner) blurredId=R.drawable.category_cutout_dinner_depth;''');p.write_text(s)
p=Path('app/src/main/res/layout/fragment_detail.xml');s=p.read_text().replace('android:paddingEnd="8dp"','android:paddingStart="0dp" android:paddingEnd="8dp"');p.write_text(s)
p=Path('app/src/main/res/layout/fragment_restaurant_map.xml');s=p.read_text().replace('android:id="@+id/mapSearch"','android:id="@+id/mapSearch" android:importantForAutofill="no"');p.write_text(s)
# Restore map search/category and update stale offline banner upon reconnection.
p=Path('app/src/main/java/vn/edu/course/foody/ui/RestaurantMapFragment.java');s=p.read_text().replace('        model = new ViewModelProvider(this).get(RestaurantMapViewModel.class);','''        model = new ViewModelProvider(this).get(RestaurantMapViewModel.class);
        if(state!=null){query=state.getString("query","");category=state.getString("category","");}
        ((EditText)view.findViewById(R.id.mapSearch)).setText(query);''');s=s.replace('chip.setChecked(i == 0);','chip.setChecked(key.equals(category));');s=s.replace('out.putBoolean("fitted", fitted);','out.putString("query",query); out.putString("category",category); out.putBoolean("fitted", fitted);');s=s.replace(' if (model != null && !model.permitted())',''' else if (getView()!=null) {
            TextView notice=requireView().findViewById(R.id.mapNotice);
            notice.setText(R.string.map_no_key);notice.setVisibility(BuildConfig.HAS_MAPS_KEY?View.GONE:View.VISIBLE);
        }
 if (model != null && !model.permitted())''');p.write_text(s)
