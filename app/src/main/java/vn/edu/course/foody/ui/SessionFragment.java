package vn.edu.course.foody.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.activity.OnBackPressedCallback;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;
import com.google.android.material.navigation.NavigationView;
import vn.edu.course.foody.R;

public final class SessionFragment extends Fragment {
    private int selected = R.id.sessionMap;
    public SessionFragment() { super(R.layout.fragment_session); }
    @Override public void onViewCreated(@NonNull View view, Bundle state) {
        if (state != null) selected = state.getInt("topic", R.id.sessionMap);
        DrawerLayout drawer = view.findViewById(R.id.sessionDrawer);
        NavigationView navigation = view.findViewById(R.id.sessionNavigation);
        view.findViewById(R.id.sessionMenu).setOnClickListener(v -> drawer.openDrawer(GravityCompat.START));
        view.findViewById(R.id.sessionBack).setOnClickListener(v -> NavHostFragment.findNavController(this).popBackStack());
        requireActivity().getOnBackPressedDispatcher().addCallback(getViewLifecycleOwner(), new OnBackPressedCallback(true) {
            @Override public void handleOnBackPressed() {
                if (drawer.isDrawerOpen(GravityCompat.START)) drawer.closeDrawer(GravityCompat.START);
                else NavHostFragment.findNavController(SessionFragment.this).popBackStack();
            }
        });
        navigation.setNavigationItemSelectedListener(item -> {
            selected = item.getItemId(); showTopic(view); drawer.closeDrawer(GravityCompat.START); return true;
        });
        showTopic(view);
    }
    private void showTopic(View view) {
        NavigationView nav = view.findViewById(R.id.sessionNavigation);
        nav.setCheckedItem(selected);
        ((TextView) view.findViewById(R.id.sessionHeading)).setText(selected == R.id.sessionMap ? R.string.session_map
                : selected == R.id.sessionDistance ? R.string.session_distance : R.string.session_quiz);
        String tag = "topic-" + selected;
        Fragment current = getChildFragmentManager().findFragmentById(R.id.sessionContent);
        if (current != null && tag.equals(current.getTag())) return;
        Fragment next = selected == R.id.sessionMap ? new RestaurantMapFragment()
                : selected == R.id.sessionDistance ? new DistanceLabFragment() : new SessionQuizFragment();
        next.setArguments(getArguments());
        getChildFragmentManager().beginTransaction().replace(R.id.sessionContent, next, tag).commit();
    }
    @Override public void onSaveInstanceState(@NonNull Bundle out) { out.putInt("topic", selected); super.onSaveInstanceState(out); }
}
