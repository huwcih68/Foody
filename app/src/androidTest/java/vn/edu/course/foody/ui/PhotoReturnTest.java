package vn.edu.course.foody.ui;

import android.animation.ValueAnimator;
import android.os.Build;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;

import androidx.activity.BackEventCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.RecyclerView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.function.Predicate;

import vn.edu.course.foody.MainActivity;
import vn.edu.course.foody.R;

import static org.junit.Assert.*;
import static org.junit.Assume.assumeTrue;

@RunWith(AndroidJUnit4.class)
public final class PhotoReturnTest {
    private static Fragment top(MainActivity a) {
        NavHostFragment host = (NavHostFragment) a.getSupportFragmentManager().findFragmentById(R.id.main);
        return host.getChildFragmentManager().getPrimaryNavigationFragment();
    }

    private static void await(ActivityScenario<MainActivity> scene, Predicate<MainActivity> ready) {
        boolean[] ok = {false};
        long deadline = SystemClock.uptimeMillis() + 15000;
        do {
            scene.onActivity(a -> ok[0] = ready.test(a));
            if (ok[0]) return;
            SystemClock.sleep(60);
        } while (SystemClock.uptimeMillis() < deadline);
        fail("Expected navigation state did not settle");
    }

    private static boolean settled(MainActivity a) {
        return top(a) instanceof DetailFragment && top(a).isResumed()
                && a.findViewById(R.id.detailName).isShown()
                && a.findViewById(R.id.detailPhoto).getAlpha() == 1f
                && !a.findViewById(R.id.bottomNav).isShown()
                && top(a).requireView().getAlpha() == 1f;
    }

    @Test public void duplicateHomeTileSeeksAndCancelsWithoutHidingTheFeature() {
        assumeTrue(Build.VERSION.SDK_INT < 26 || ValueAnimator.areAnimatorsEnabled());
        try (ActivityScenario<MainActivity> scene = ActivityScenario.launch(MainActivity.class)) {
            await(scene, a -> a.<ViewGroup>findViewById(R.id.homeDishes).getChildCount() > 0
                    && a.<ImageView>findViewById(R.id.tilePhoto).getDrawable() != null);
            View[] tapped = new View[1];
            int[] scroll = new int[2];
            scene.onActivity(a -> {
                ViewGroup dishes = a.findViewById(R.id.homeDishes);
                View tile = dishes.getChildAt(0);
                tapped[0] = tile.findViewById(R.id.tilePhoto);
                assertEquals(a.findViewById(R.id.homeFeaturePhoto).getTag(R.id.restaurantPhotoId),
                        tapped[0].getTag(R.id.restaurantPhotoId));
                int[] xy = new int[2];
                tile.getLocationInWindow(xy);
                a.findViewById(R.id.homeScroll).scrollTo(0, xy[1] - a.findViewById(R.id.main).getHeight() / 3);
                a.findViewById(R.id.homeDishesScroll).scrollTo(14, 0);
                scroll[0] = a.findViewById(R.id.homeScroll).getScrollY();
                scroll[1] = a.findViewById(R.id.homeDishesScroll).getScrollX();
                assertTrue(scroll[0] > 0);
                tile.performClick();
            });
            await(scene, PhotoReturnTest::settled);
            scene.onActivity(a -> {
                assertEquals(tapped[0].getTransitionName(), a.findViewById(R.id.detailPhoto).getTransitionName());
                a.getOnBackPressedDispatcher().dispatchOnBackStarted(new BackEventCompat(0, 300, 0, 0));
                a.getOnBackPressedDispatcher().dispatchOnBackProgressed(new BackEventCompat(160, 300, .55f, 0));
                assertEquals(.45f, top(a).requireView().getAlpha(), .01f);
                assertEquals(0f, tapped[0].getAlpha(), 0);
                assertEquals(1f, a.findViewById(R.id.homeFeaturePhoto).getAlpha(), 0);
                a.getOnBackPressedDispatcher().dispatchOnBackCancelled();
            });
            await(scene, PhotoReturnTest::settled);
            scene.onActivity(a -> {
                a.findViewById(R.id.detailScroll).scrollTo(0, 10000);
                a.findViewById(R.id.back).performClick();
                a.getOnBackPressedDispatcher().onBackPressed();
            });
            await(scene, a -> top(a) instanceof HomeFragment && top(a).isResumed());
            scene.onActivity(a -> {
                assertSame(tapped[0], a.findViewById(R.id.tilePhoto));
                assertEquals(1f, tapped[0].getAlpha(), 0);
                assertEquals(scroll[0], a.findViewById(R.id.homeScroll).getScrollY());
                assertEquals(scroll[1], a.findViewById(R.id.homeDishesScroll).getScrollX());
            });
        }
    }

    @Test public void nestedReviewRecreationReturnsToSearchAndOpensAgain() {
        try (ActivityScenario<MainActivity> scene = ActivityScenario.launch(MainActivity.class)) {
            scene.onActivity(a -> a.openBrowse("ALL"));
            await(scene, a -> top(a) instanceof BrowseFragment && top(a).isResumed());
            scene.onActivity(a -> a.<EditText>findViewById(R.id.search).setText("Pho Nha Moc"));
            await(scene, a -> a.<RecyclerView>findViewById(R.id.restaurantList).getAdapter().getItemCount() == 1
                    && a.findViewById(R.id.rowPhoto) != null);
            scene.onActivity(a -> a.<RecyclerView>findViewById(R.id.restaurantList).getChildAt(0).performClick());
            await(scene, PhotoReturnTest::settled);
            scene.onActivity(a -> a.findViewById(R.id.openReview).performClick());
            await(scene, a -> top(a) instanceof ReviewFragment && top(a).isResumed());
            scene.recreate();
            await(scene, a -> top(a) instanceof ReviewFragment && top(a).isResumed());
            scene.onActivity(a -> a.getOnBackPressedDispatcher().onBackPressed());
            await(scene, PhotoReturnTest::settled);
            for (int i = 0; i < 3; i++) {
                scene.onActivity(a -> a.getOnBackPressedDispatcher().onBackPressed());
                await(scene, a -> top(a) instanceof BrowseFragment && top(a).isResumed()
                        && a.<RecyclerView>findViewById(R.id.restaurantList).getChildCount() == 1);
                scene.onActivity(a -> {
                    assertEquals("Pho Nha Moc", a.<EditText>findViewById(R.id.search).getText().toString());
                    assertEquals(1f, a.findViewById(R.id.rowPhoto).getAlpha(), 0);
                });
                if (i < 2) {
                    scene.onActivity(a -> a.<RecyclerView>findViewById(R.id.restaurantList).getChildAt(0).performClick());
                    await(scene, PhotoReturnTest::settled);
                }
            }
        }
    }

    @Test public void suggestionReturnsToItsOwnImageAndKeepsQuery() {
        try (ActivityScenario<MainActivity> scene = ActivityScenario.launch(MainActivity.class)) {
            scene.onActivity(a -> a.openBrowse("ALL"));
            await(scene, a -> top(a) instanceof BrowseFragment && top(a).isResumed());
            scene.onActivity(a -> {
                EditText search = a.findViewById(R.id.search);
                search.requestFocus();
                search.setText("Pho Nha Moc");
            });
            await(scene, a -> a.findViewById(R.id.suggestionImage) != null &&
                    a.<ImageView>findViewById(R.id.suggestionImage).getDrawable() != null);
            scene.onActivity(a -> a.<ViewGroup>findViewById(R.id.searchSuggestions).getChildAt(0).performClick());
            await(scene, PhotoReturnTest::settled);
            scene.onActivity(a -> {
                assertEquals(a.findViewById(R.id.suggestionImage).getTransitionName(),
                        a.findViewById(R.id.detailPhoto).getTransitionName());
                a.getOnBackPressedDispatcher().onBackPressed();
            });
            await(scene, a -> top(a) instanceof BrowseFragment && top(a).isResumed());
            scene.onActivity(a -> {
                assertTrue(a.findViewById(R.id.searchSuggestions).isShown());
                assertEquals(1f, a.findViewById(R.id.suggestionImage).getAlpha(), 0);
                assertEquals("Pho Nha Moc", a.<EditText>findViewById(R.id.search).getText().toString());
            });
        }
    }

    @Test public void savedCardReturnsThenRemovalFallsBackWithoutBorrowingAnotherPhoto() {
        try (ActivityScenario<MainActivity> scene = ActivityScenario.launch(MainActivity.class)) {
            scene.onActivity(a -> a.openBrowse("ALL"));
            await(scene, a -> top(a) instanceof BrowseFragment && a.findViewById(R.id.rowFavorite) != null);
            long[] id = {0};
            boolean[] wasSaved = {false};
            scene.onActivity(a -> {
                View first = a.<RecyclerView>findViewById(R.id.restaurantList).getChildAt(0);
                id[0] = (Long) first.findViewById(R.id.rowPhoto).getTag(R.id.restaurantPhotoId);
                View heart = first.findViewById(R.id.rowFavorite);
                wasSaved[0] = heart.isSelected();
                if (!wasSaved[0]) heart.performClick();
            });
            await(scene, a -> a.findViewById(R.id.rowFavorite).isSelected());
            scene.onActivity(a -> a.openBrowse("SAVED"));
            await(scene, a -> a.<android.widget.CompoundButton>findViewById(R.id.filterFavorites).isChecked()
                    && a.<RecyclerView>findViewById(R.id.restaurantList).findViewHolderForItemId(id[0]) != null);
            for (int round = 0; round < (wasSaved[0] ? 1 : 2); round++) {
                scene.onActivity(a -> a.<RecyclerView>findViewById(R.id.restaurantList)
                        .findViewHolderForItemId(id[0]).itemView.performClick());
                await(scene, PhotoReturnTest::settled);
                if (round == 1) {
                    scene.onActivity(a -> a.findViewById(R.id.favorite).performClick());
                    await(scene, a -> !a.findViewById(R.id.favorite).isSelected()
                            && a.<RecyclerView>findViewById(R.id.restaurantList)
                            .findViewHolderForItemId(id[0]) == null);
                }
                scene.onActivity(a -> a.findViewById(R.id.back).performClick());
                await(scene, a -> top(a) instanceof BrowseFragment && top(a).isResumed());
                scene.onActivity(a -> {
                    assertTrue(a.<android.widget.CompoundButton>findViewById(R.id.filterFavorites).isChecked());
                    RecyclerView rows = a.findViewById(R.id.restaurantList);
                    for (int i = 0; i < rows.getChildCount(); i++)
                        assertEquals(1f, rows.getChildAt(i).findViewById(R.id.rowPhoto).getAlpha(), 0);
                });
            }
        }
    }
}
