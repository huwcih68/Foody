from pathlib import Path
for p in Path('app/src/main/res/layout').glob('*.xml'):
 s=p.read_text(); s=s.replace('androidx.appcompat.widget.AppCompatImageButton','vn.edu.course.foody.ui.GlassImageButton')
 if p.name=='item_restaurant.xml': s=s.replace('vn.edu.course.foody.ui.GlassImageButton','vn.edu.course.foody.ui.FavoriteGlassButton')
 p.write_text(s)
p=Path('app/src/main/java/vn/edu/course/foody/ui/RestaurantAdapter.java');s=p.read_text();s=s.replace('holder.favorite.setImageResource(restaurant.favorite\n                ? R.drawable.ic_tab_saved_filled : R.drawable.ic_tab_saved);','((FavoriteGlassButton) holder.favorite).setSaved(restaurant.favorite);');s=s.replace('FoodyMotion.pop(v);','FoodyMotion.pop(v);\n            ((FavoriteGlassButton) holder.favorite).setSaved(!restaurant.favorite);');p.write_text(s)
p=Path('app/src/main/java/vn/edu/course/foody/ui/DetailFragment.java');s=p.read_text().replace('back.setBackgroundResource(R.drawable.foody_photo_remove_background);','');p.write_text(s)
