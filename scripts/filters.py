from pathlib import Path
p=Path('app/src/main/java/vn/edu/course/foody/ui/BrowseFragment.java');s=p.read_text(); a=s.index('        if (filters.getCheckedChipId()',s.index('private static void moveIndicator'));b=s.index('\n    private void showSettings',a)
s=s[:a]+'''        ((LiquidFilterIndicator) indicator).select(filters, scroll, animate);
    }
'''+s[b:];p.write_text(s)
p=Path('app/src/main/res/layout/fragment_browse.xml');s=p.read_text();a=s.index('        <View\n            android:id="@+id/filterIndicator"');b=s.index('/>',a)+2;s=s[:a]+s[b:];a=s.index('    <HorizontalScrollView');s=s[:a]+'''    <vn.edu.course.foody.ui.LiquidFilterIndicator
        android:id="@+id/filterIndicator" android:layout_width="match_parent"
        android:layout_height="match_parent" android:importantForAccessibility="no" />
'''+s[a:];p.write_text(s)
p=Path('app/src/main/res/values/foody_styles.xml');s=p.read_text().replace('<item name="chipBackgroundColor">@color/figma_chip_fill</item>','<item name="chipBackgroundColor">@android:color/transparent</item>');p.write_text(s)
p=Path('app/src/main/java/vn/edu/course/foody/ui/RestaurantAdapter.java');s=p.read_text().replace('\n            ((FavoriteGlassButton) holder.favorite).setSaved(!restaurant.favorite);','');p.write_text(s)
# Injectable read/settings seam keeps production Room and platform preferences behind the ViewModel.
p=Path('app/src/main/java/vn/edu/course/foody/ui/BrowseViewModel.java');s=p.read_text().replace('private final FoodyPreferences preferences;','''interface Source { LiveData<List<RestaurantSummary>> observeAll(); }
    interface Order { boolean isNameOrder(); void setNameOrder(boolean enabled); }
    private final Order preferences;''');a=s.index('        super(application);');b=s.index('\n    LiveData<State> state()',a)
s=s[:a]+'''        this(application, saved, ((FoodyApplication) application).repository()::observeAll,
                new Order() {
                    final FoodyPreferences settings = ((FoodyApplication) application).preferences();
                    public boolean isNameOrder() { return settings.isNameOrder(); }
                    public void setNameOrder(boolean enabled) { settings.setNameOrder(enabled); }
                });
    }

    BrowseViewModel(Application application, SavedStateHandle saved, Source source, Order order) {
        super(application);
        this.saved = saved;
        this.preferences = order;
        state.addSource(source.observeAll(), items -> { restaurants = items; publish(); });
    }
'''+s[b:];p.write_text(s)
