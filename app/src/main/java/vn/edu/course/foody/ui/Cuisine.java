package vn.edu.course.foody.ui;

import vn.edu.course.foody.R;

enum Cuisine {
    NOODLES("noodles", R.string.category_noodles),
    RICE("rice", R.string.category_rice),
    CAFE("cafe", R.string.category_cafe),
    OTHER("other", R.string.category_other);

    final String key;
    final int label;
    Cuisine(String key, int label) {
        this.key = key;
        this.label = label;
    }

    static Cuisine fromKey(String key) {
        for (Cuisine cuisine : values()) {
            if (cuisine.key.equals(key)) return cuisine;
        }
        return OTHER;
    }
}
