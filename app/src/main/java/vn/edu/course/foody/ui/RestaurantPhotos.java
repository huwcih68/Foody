package vn.edu.course.foody.ui;

import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.LruCache;
import android.widget.ImageView;
import java.lang.ref.WeakReference;
import vn.edu.course.foody.data.ContributionPhotos;

/** Bounded resource cache shared by list and detail; decoding never blocks navigation. */
final class RestaurantPhotos {
    private static final LruCache<Integer,Bitmap> CACHE=new LruCache<Integer,Bitmap>(20*1024*1024){
        protected int sizeOf(Integer key,Bitmap b){return b.getAllocationByteCount();}
    };
    static void load(ImageView view,int resource){
        boolean sameImage = Integer.valueOf(resource).equals(view.getTag());
        view.setTag(resource);Bitmap cached=CACHE.get(resource);
        if(cached!=null){view.setImageBitmap(cached);return;}
        if (!sameImage) view.setImageDrawable(null);
        Resources resources=view.getResources();WeakReference<ImageView> ref=new WeakReference<>(view);
        ContributionPhotos.IO.execute(()->{
            BitmapFactory.Options options=new BitmapFactory.Options(); options.inJustDecodeBounds=true;
            BitmapFactory.decodeResource(resources,resource,options);options.inSampleSize=1;
            while(Math.max(options.outWidth,options.outHeight)/options.inSampleSize>1400)options.inSampleSize*=2;
            options.inJustDecodeBounds=false;Bitmap image=BitmapFactory.decodeResource(resources,resource,options);
            if(image==null)return;CACHE.put(resource,image);ImageView target=ref.get();
            if(target!=null)target.post(()->{ImageView current=ref.get();if(current!=null && Integer.valueOf(resource).equals(current.getTag()))current.setImageBitmap(image);});
        });
    }
}
