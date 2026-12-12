package vn.edu.course.foody.ui;

import android.content.Context;
import android.graphics.*;
import android.util.AttributeSet;
import android.view.View;
import android.widget.HorizontalScrollView;
import com.google.android.material.chip.ChipGroup;
import androidx.dynamicanimation.animation.*;
import vn.edu.course.foody.R;

public final class LiquidFilterIndicator extends View {
    private float left, right;
    private boolean initialized;
    private HorizontalScrollView scroll;
    private final Paint paint=new Paint(3);
    private final Path path=new Path();
    private final GlassBackdrop backdrop=new GlassBackdrop(this);
    private final SpringAnimation leading=new SpringAnimation(this,new FloatPropertyCompat<LiquidFilterIndicator>("left") {
        public float getValue(LiquidFilterIndicator v){return v.left;}
        public void setValue(LiquidFilterIndicator v,float f){v.left=f;v.invalidate();}
    }).setSpring(new SpringForce().setStiffness(380).setDampingRatio(.8f));
    private final SpringAnimation trailing=new SpringAnimation(this,new FloatPropertyCompat<LiquidFilterIndicator>("right") {
        public float getValue(LiquidFilterIndicator v){return v.right;}
        public void setValue(LiquidFilterIndicator v,float f){v.right=f;v.invalidate();}
    }).setSpring(new SpringForce().setStiffness(280).setDampingRatio(.85f));
    public LiquidFilterIndicator(Context c,AttributeSet a){super(c,a);}
    void select(ChipGroup chips,HorizontalScrollView scroll,boolean animate){
        this.scroll=scroll;View selected=chips.findViewById(chips.getCheckedChipId());
        if(selected==null || selected.getWidth()==0)return;
        float l=selected.getLeft(),r=selected.getRight();
        if(animate && initialized && FoodyMotion.enabled(getContext())){leading.animateToFinalPosition(l);trailing.animateToFinalPosition(r);}
        else if(!initialized || !leading.isRunning() && !trailing.isRunning()){left=l;right=r;initialized=true;}
        invalidate();
    }
    @Override public void draw(Canvas c){if(!GlassBackdrop.capturing)super.draw(c);}
    protected void onDraw(Canvas c){
        if(!initialized)return;float d=getResources().getDisplayMetrics().density;
        float x=scroll==null?0:scroll.getScrollX();float l=left-x,r=right-x;
        path.rewind();path.addRoundRect(l,8*d,r,56*d,24*d,24*d,Path.Direction.CW);
        c.save();c.clipPath(path);backdrop.draw(c);paint.setColor(getContext().getColor(R.color.foody_tint));paint.setAlpha(155);c.drawPath(path,paint);c.restore();
        paint.setColor(0x99ffffff);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(d);c.drawPath(path,paint);paint.setStyle(Paint.Style.FILL);
    }
    protected void onAttachedToWindow(){super.onAttachedToWindow();backdrop.attach();}
    protected void onDetachedFromWindow(){backdrop.detach();leading.cancel();trailing.cancel();super.onDetachedFromWindow();}
}
