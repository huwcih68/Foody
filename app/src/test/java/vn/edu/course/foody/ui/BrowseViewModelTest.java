package vn.edu.course.foody.ui;

import android.app.Application;
import androidx.arch.core.executor.testing.InstantTaskExecutorRule;
import androidx.lifecycle.*;
import org.junit.*;
import java.util.*;
import vn.edu.course.foody.data.*;
import static org.junit.Assert.*;
import static org.mockito.Mockito.mock;

public class BrowseViewModelTest {
    @Rule public InstantTaskExecutorRule main=new InstantTaskExecutorRule();
    private static final class FakeSource implements BrowseViewModel.Source {
        final MutableLiveData<List<RestaurantSummary>> rows=new MutableLiveData<>();
        public LiveData<List<RestaurantSummary>> observeAll(){return rows;}
    }
    private static final class FakeOrder implements BrowseViewModel.Order {
        boolean alphabetical;
        public boolean isNameOrder(){return alphabetical;}
        public void setNameOrder(boolean enabled){alphabetical=enabled;}
    }
    private FakeSource source;
    private BrowseViewModel model;
    private final androidx.lifecycle.Observer<BrowseViewModel.State> observer=s->{};
    @Before public void setup(){source=new FakeSource();model=new BrowseViewModel(mock(Application.class),new SavedStateHandle(),source,new FakeOrder());model.state().observeForever(observer);}
    @After public void cleanup(){model.state().removeObserver(observer);}
    private static RestaurantSummary place(long id,String name,String category,boolean favorite){
        RestaurantSummary row=new RestaurantSummary();row.restaurant=new Restaurant(id,name,"Đường Nguyễn Du","",category,favorite);return row;
    }
    @Test public void searchIgnoresVietnameseAccentsAndCombinesWithCuisine(){
        source.rows.setValue(Arrays.asList(place(1,"Phở Đậm","noodles",false),place(2,"Cà phê Đậm","cafe",true)));
        model.setQuery("dam");model.setFilter(BrowseViewModel.Filter.NOODLES);
        assertEquals(1,model.state().getValue().items.size());assertEquals(1,model.state().getValue().items.get(0).restaurant.id);
    }
    @Test public void removingFavoriteUpdatesSavedListFromRepositoryEmission(){
        model.setFilter(BrowseViewModel.Filter.SAVED);source.rows.setValue(Collections.singletonList(place(2,"Cà phê","cafe",true)));
        assertEquals(1,model.state().getValue().items.size());source.rows.setValue(Collections.singletonList(place(2,"Cà phê","cafe",false)));
        assertTrue(model.state().getValue().items.isEmpty());
    }
    @Test public void leavingSavedRestoresPreviousCuisineAndSearch(){
        model.setFilter(BrowseViewModel.Filter.RICE);model.setQuery("bep");model.setFilter(BrowseViewModel.Filter.SAVED);model.restoreBeforeSaved();
        assertEquals(BrowseViewModel.Filter.RICE,model.filter());assertEquals("bep",model.query());
    }
    @Test public void restoredHandleRetainsFiltersWithoutReadingDisk(){
        SavedStateHandle saved=new SavedStateHandle();saved.set("query","pho");saved.set("filter","NOODLES");
        BrowseViewModel restored=new BrowseViewModel(mock(Application.class),saved,source,new FakeOrder());
        assertEquals("pho",restored.query());assertEquals(BrowseViewModel.Filter.NOODLES,restored.filter());
    }
    @Test public void nameOrderingDoesNotMutateRepositoryList(){
        List<RestaurantSummary> original=Arrays.asList(place(1,"Z","rice",false),place(2,"An","rice",false));source.rows.setValue(original);model.setNameOrder(true);
        assertEquals(2,model.state().getValue().items.get(0).restaurant.id);assertEquals(1,original.get(0).restaurant.id);
    }
}
