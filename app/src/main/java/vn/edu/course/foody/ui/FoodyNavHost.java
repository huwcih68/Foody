package vn.edu.course.foody.ui;

import android.content.Context;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.Lifecycle;
import androidx.navigation.NavBackStackEntry;
import androidx.navigation.NavOptions;
import androidx.navigation.Navigator;
import androidx.navigation.fragment.FragmentNavigator;
import androidx.navigation.fragment.NavHostFragment;

import java.util.List;

import vn.edu.course.foody.R;

/** Keep the actual card hierarchy underneath a detail visit. NavController still owns every pop. */
public final class FoodyNavHost extends NavHostFragment {
    @SuppressWarnings("deprecation")
    @NonNull @Override protected FragmentNavigator createFragmentNavigator() {
        return new PhotoNavigator(requireContext(), getChildFragmentManager(), getId());
    }

    @Navigator.Name("fragment")
    private static final class PhotoNavigator extends FragmentNavigator {
        private final FragmentManager manager;
        private final int container;

        PhotoNavigator(Context context, FragmentManager manager, int container) {
            super(context, manager, container);
            this.manager = manager;
            this.container = container;
        }

        @Override public void navigate(@NonNull List<NavBackStackEntry> entries,
                                       @Nullable NavOptions options, @Nullable Navigator.Extras extras) {
            Fragment source = manager.getPrimaryNavigationFragment();
            NavBackStackEntry next = entries.size() == 1 ? entries.get(0) : null;
            Bundle args = next == null ? null : next.getArguments();
            int id = next == null ? 0 : next.getDestination().getId();
            boolean fromCard = id == R.id.detailFragment && args != null
                    && args.containsKey(RestaurantPhotoReveal.SOURCE);
            boolean child = source instanceof DetailFragment
                    && (id == R.id.reviewFragment || id == R.id.restaurantMapFragment);
            if (source == null || !(fromCard || child) || manager.isStateSaved()
                    || (options != null && options.shouldRestoreState())) {
                super.navigate(entries, options, extras);
                return;
            }
            // Use the same entry tag/back-stack name as FragmentNavigator for restore and pop.
            Destination destination = (Destination) next.getDestination();
            Fragment target = manager.getFragmentFactory().instantiate(
                    source.requireContext().getClassLoader(), destination.getClassName());
            target.setArguments(args);
            manager.beginTransaction().setReorderingAllowed(true)
                    .setMaxLifecycle(source, Lifecycle.State.STARTED).hide(source)
                    .add(container, target, next.getId()).setPrimaryNavigationFragment(target)
                    .addToBackStack(next.getId()).commit();
            getState().push(next);
        }
    }
}
