package vn.edu.course.foody.ui;

import android.os.Bundle;
import android.view.*;
import android.widget.*;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.SavedStateHandle;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;
import com.google.android.material.button.MaterialButton;
import vn.edu.course.foody.R;

/** Năm câu hỏi trang 26, có giải thích và giữ đáp án khi xoay màn hình. */
public final class SessionQuizFragment extends Fragment {
    public static final class State extends ViewModel { final SavedStateHandle saved; public State(SavedStateHandle saved){this.saved=saved;} }
    private final String[] questions={"1. Android 13: từ chối vị trí nhiều lần, ứng dụng nên làm gì?", "2. Photo picker cần quyền nào?", "3. Chia sẻ vị trí một lần nên chọn mức ưu tiên nào?", "4. Lưu token đăng nhập ở đâu?", "5. R8 có bảo vệ API key trong APK không?"};
    private final String[][] choices={{"Tiếp tục ép mở hộp thoại quyền", "Giữ tính năng còn lại và hướng dẫn mở Cài đặt", "Đóng ứng dụng"}, {"READ_MEDIA_IMAGES", "CAMERA", "Không cần quyền thư viện ảnh"}, {"BALANCED_POWER_ACCURACY", "Luôn HIGH_ACCURACY", "PASSIVE để luôn lấy vị trí mới"}, {"Ghi token rõ trong SharedPreferences", "Mã hóa token bằng AES-GCM, giữ khóa trong Android Keystore", "Chỉ mã hóa Base64"}, {"Có, không ai đọc được", "Không; cần hạn chế key theo package, SHA-1 và API", "Có nếu đổi tên class"}};
    private final int[] answers={1,2,0,1,1};
    private final String[] explanations={"Trang 6–7, 28: hệ thống có thể không hỏi lại. Không chặn bản đồ; cung cấp lối mở Settings.", "Trang 13: picker cấp URI cho ảnh đã chọn. Không xin quyền đọc toàn bộ thư viện.", "Trang 8–9: chọn ưu tiên thấp nhất đáp ứng nhu cầu; balanced phù hợp chia sẻ một lần. Kết quả vẫn có thể null.", "Trang 18, 33: Keystore giữ khóa, không giữ dữ liệu token. Lưu IV + ciphertext; IV không phải bí mật.", "Trang 22, 25: R8 thu gọn và làm khó dịch ngược, không che giấu bí mật trong APK."};
    @Override public View onCreateView(@NonNull LayoutInflater inflater,ViewGroup parent,Bundle bundle){
        State state=new ViewModelProvider(this).get(State.class);
        ScrollView scroll=new ScrollView(requireContext());LinearLayout box=new LinearLayout(requireContext());box.setOrientation(LinearLayout.VERTICAL);int pad=(int)(16*getResources().getDisplayMetrics().density);box.setPadding(pad,pad,pad,pad);scroll.addView(box);
        for(int i=0;i<5;i++){
            final int index=i;TextView question=label(box,questions[i]);question.setTypeface(android.graphics.Typeface.SERIF,android.graphics.Typeface.BOLD);question.setTextSize(20);
            RadioGroup group=new RadioGroup(requireContext());group.setOrientation(LinearLayout.VERTICAL);Integer stored=state.saved.get("q"+i);
            for(int n=0;n<3;n++){RadioButton choice=new RadioButton(requireContext());choice.setId(View.generateViewId());choice.setText(choices[i][n]);choice.setTextSize(16);choice.setMinHeight(pad*3);group.addView(choice);if(stored!=null && stored==n)group.check(choice.getId());}
            box.addView(group);TextView feedback=label(box,"");feedback.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
            if(stored!=null)feedback.setText((stored==answers[i]?"Đúng. ":"Chưa đúng. ")+explanations[i]);
            group.setOnCheckedChangeListener((g,id)->{int selected=g.indexOfChild(g.findViewById(id));state.saved.set("q"+index,selected);feedback.setText((selected==answers[index]?"Đúng. ":"Chưa đúng. ")+explanations[index]);FoodyMotion.fade(feedback);});
        }
        MaterialButton restart=new MaterialButton(requireContext());restart.setText("Làm lại bài ôn tập");restart.setOnClickListener(v->{for(int i=0;i<5;i++)state.saved.remove("q"+i);getParentFragmentManager().beginTransaction().replace(getId(),new SessionQuizFragment()).commit();});box.addView(restart);
        return scroll;
    }
    private TextView label(LinearLayout box,String text){TextView t=new TextView(requireContext());t.setText(text);t.setTextSize(16);t.setTextColor(requireContext().getColor(R.color.foody_ink));t.setPadding(0,20,0,12);box.addView(t);return t;}
}
