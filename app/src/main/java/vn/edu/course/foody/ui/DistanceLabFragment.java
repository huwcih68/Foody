package vn.edu.course.foody.ui;

import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.*;
import android.widget.*;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.SavedStateHandle;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;
import com.google.android.material.button.MaterialButton;
import vn.edu.course.foody.R;
import vn.edu.course.foody.data.GeoMath;
import java.util.Locale;

/** Mọi bước hiển thị dùng đúng các giá trị trung gian của GeoMath. */
public final class DistanceLabFragment extends Fragment {
    public static final class State extends ViewModel {
        final SavedStateHandle saved;
        public State(SavedStateHandle saved) { this.saved = saved; }
    }
    private State model;
    private EditText[] fields;
    private int[] fieldIds;
    private TextView[] lines;
    private TextView result;
    private MaterialButton play;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private int step = -1;
    private int delay = 1000;
    private boolean playing;
    private double[] values;
    private double[] input;
    private final Runnable tick = new Runnable() { public void run() {
        if (!playing || getView() == null) return;
        advance(); if (playing) handler.postDelayed(this, delay);
    }};
    @Override public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup parent, Bundle state) {
        model = new ViewModelProvider(this).get(State.class);
        ScrollView scroll = new ScrollView(requireContext());
        LinearLayout box = new LinearLayout(requireContext()); box.setOrientation(LinearLayout.VERTICAL); int pad = dp(16); box.setPadding(pad,pad,pad,pad); scroll.addView(box);
        text(box, "Lọc quán theo khoảng cách", true);
        text(box, "Khoảng cách đường chim bay theo Haversine. Mô hình cầu, không phải độ dài tuyến đường. Mở rộng từ Session 6, trang 12.", false);
        fieldIds = model.saved.get("fieldIds"); if (fieldIds == null) { fieldIds = new int[4]; for(int i=0;i<4;i++) fieldIds[i]=View.generateViewId(); model.saved.set("fieldIds",fieldIds); }
        fields = new EditText[4]; String[] labels = {"A · Vĩ độ", "A · Kinh độ", "B · Vĩ độ", "B · Kinh độ"}; String[] defaults = {"10.7725", "106.6980", "10.7798", "106.6990"};
        for (int i=0;i<4;i++) {
            TextView label = text(box, labels[i], false); fields[i] = new EditText(requireContext()); fields[i].setId(fieldIds[i]); label.setLabelFor(fields[i].getId());
            fields[i].setSaveEnabled(false); fields[i].setInputType(12290); fields[i].setText(model.saved.get("field"+i) == null ? defaults[i] : model.saved.get("field"+i)); fields[i].setMinHeight(dp(48)); box.addView(fields[i]);
            final int fieldIndex = i;
            fields[i].addTextChangedListener(new android.text.TextWatcher() {
                public void beforeTextChanged(CharSequence s,int start,int count,int after) { }
                public void onTextChanged(CharSequence s,int start,int before,int count) { pause(); values=null; step=-1; render(); }
                public void afterTextChanged(android.text.Editable e) { model.saved.set("field"+fieldIndex,e.toString()); }
            });
        }
        button(box,"Tính toàn bộ", () -> { pause(); if (calculate()) { step=6; render(); } });
        play = button(box,"Play · Chạy từng bước", () -> {
            if (playing) pause(); else if (calculate()) { if (step>=6) step=-1; playing=true; play.setText("Pause · Tạm dừng"); handler.post(tick); }
        });
        play.setBackgroundTintList(android.content.res.ColorStateList.valueOf(requireContext().getColor(R.color.foody_primary)));
        play.setTextColor(requireContext().getColor(R.color.foody_on_primary));
        button(box,"Previous Step · Bước trước", () -> { pause(); if(calculate()) { step=Math.max(-1,step-1); render(); } });
        button(box,"Next Step · Bước tiếp", () -> { pause(); if(calculate()) advance(); });
        button(box,"Restart · Bắt đầu lại", () -> { pause(); if(calculate()) { step=-1; render(); } });
        text(box,"Tốc độ phát",true);
        Spinner speed = new Spinner(requireContext()); speed.setMinimumHeight(dp(48)); speed.setContentDescription("Tốc độ phát");
        speed.setAdapter(new ArrayAdapter<>(requireContext(),android.R.layout.simple_spinner_dropdown_item,new String[]{"0,5×", "1×", "2×", "4×"}));
        Integer choice=model.saved.get("speed"); speed.setSelection(choice == null ? 1 : choice);
        speed.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            public void onNothingSelected(AdapterView<?> p) { }
            public void onItemSelected(AdapterView<?> p, View v,int pos,long id) { delay=new int[]{2000,1000,500,250}[pos]; model.saved.set("speed",pos); if(playing) {handler.removeCallbacks(tick);handler.postDelayed(tick,delay);} }
        });box.addView(speed);
        result = text(box,"",false); result.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        lines = new TextView[7]; for(int i=0;i<7;i++) { lines[i]=text(box,"",false); lines[i].setTypeface(Typeface.MONOSPACE); lines[i].setTextIsSelectable(true); lines[i].setPadding(dp(12),dp(12),dp(12),dp(12)); }
        Integer restored=model.saved.get("step"); if(restored!=null && calculate()) step=restored; render(); return scroll;
    }
    private boolean calculate() {
        try {
            input = new double[4]; for(int i=0;i<4;i++) input[i]=Double.parseDouble(fields[i].getText().toString().trim());
            values=GeoMath.stages(input[0],input[1],input[2],input[3]); return true;
        } catch(IllegalArgumentException e) { fields[0].setError(getString(R.string.map_coordinate_error)); fields[0].requestFocus(); return false; }
    }
    private void advance() { step=Math.min(6,step+1); if(step==6) pause(); render(); }
    private void pause() { playing=false;handler.removeCallbacks(tick);if(play!=null)play.setText("Play · Chạy từng bước"); }
    private void render() {
        if(result==null || lines==null) return;
        model.saved.set("step",step);
        result.setText(values==null ? "Nhập tọa độ rồi chọn tính toàn bộ hoặc chạy từng bước." : step<0 ? "Sẵn sàng · 7 bước" : "Bước "+(step+1)+" / 7"+(step==6 ? String.format(Locale.getDefault()," · %.3f km",values[6]) : ""));
        String[] code={"φ₁ = radians(latA)","φ₂ = radians(latB)","Δφ = φ₂ − φ₁","Δλ = radians(lngB − lngA)","a = sin²(Δφ/2) + cos(φ₁)·cos(φ₂)·sin²(Δλ/2)","c = 2·atan2(√a, √(1−a))","d = R·c; R = 6371.0088 km"};
        for(int i=0;i<7;i++) {
            if(lines[i]==null) continue;
            String before = values==null ? "" : i==0 ? "latA="+input[0] : i==1 ? "latB="+input[2] : i==2 ? "φ₁="+values[0]+", φ₂="+values[1] : i==3 ? "lngA="+input[1]+", lngB="+input[3] : i==4 ? "Δφ="+values[2]+", Δλ="+values[3] : i==5 ? "a="+values[4] : "c="+values[5];
            lines[i].setText((i==step ? "▶ " : (i<step ? "✓ " : ""))+(i+1)+". "+code[i]+(values!=null && i<=step ? "\nTrước: "+before+"\nSau: "+String.format(Locale.ROOT,"%.10f",values[i])+(i==6?" km":"") : ""));
            lines[i].setBackgroundColor(requireContext().getColor(i==step ? R.color.foody_tint : R.color.foody_surface));
            if(i==step) FoodyMotion.fade(lines[i]);
        }
    }
    private TextView text(LinearLayout box,String value,boolean heading) { TextView t=new TextView(requireContext());t.setText(value);t.setTextSize(heading?22:16);t.setTextColor(requireContext().getColor(R.color.foody_ink));t.setTypeface(android.graphics.Typeface.SERIF,heading?Typeface.BOLD:Typeface.NORMAL);t.setPadding(0,dp(8),0,dp(8));box.addView(t);return t; }
    private MaterialButton button(LinearLayout box,String label,Runnable action) { MaterialButton b=(MaterialButton)getLayoutInflater().inflate(R.layout.item_session_control,box,false);b.setText(label);b.setMinHeight(dp(48));b.setOnClickListener(v->action.run());box.addView(b,new LinearLayout.LayoutParams(-1,-2));return b; }
    private int dp(int n) { return Math.round(n*getResources().getDisplayMetrics().density); }
    @Override public void onSaveInstanceState(@NonNull Bundle out) { for(int i=0;i<4;i++)model.saved.set("field"+i,fields[i].getText().toString()); super.onSaveInstanceState(out); }
    @Override public void onStop() { pause(); super.onStop(); }
    @Override public void onDestroyView() { for(int i=0;i<4;i++)model.saved.set("field"+i,fields[i].getText().toString());pause();result=null;lines=null;play=null;super.onDestroyView(); }
}
