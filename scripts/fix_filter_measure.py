from pathlib import Path
p=Path('app/src/main/res/layout/fragment_browse.xml');s=p.read_text().replace('android:layout_height="match_parent" android:importantForAccessibility="no" />','android:layout_height="65dp" android:importantForAccessibility="no" />');p.write_text(s)
p=Path('app/src/androidTest/java/vn/edu/course/foody/VisualSmokeTest.java');s=p.read_text().replace('        fail("Expected UI was not ready");','''        scenario.onActivity(a->{androidx.recyclerview.widget.RecyclerView l=a.findViewById(R.id.restaurantList);
            if(l!=null)android.util.Log.e("FoodyQA","list height="+l.getHeight()+" rows="+(l.getAdapter()==null?-1:l.getAdapter().getItemCount()));});
        try{capture("failed");}catch(Exception ignored){}
        fail("Expected UI was not ready");''');p.write_text(s)
