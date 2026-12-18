package vn.edu.course.foody.data;

import org.junit.Test;

import static org.junit.Assert.*;

public class RestaurantWebsiteTest {
    @Test public void websiteIsOptionalAndBareHostsUseHttps() {
        RestaurantSubmission draft = new RestaurantSubmission();
        assertTrue(draft.validWebsite());
        draft.website = " example.com/menu?q=ph%E1%BB%9F#today ";
        assertTrue(draft.validWebsite());
        assertEquals("https://example.com/menu?q=ph%E1%BB%9F#today", draft.normalizedWebsite());
        draft.website = "http://example.com:8080/menu";
        assertTrue(draft.validWebsite());
        draft.website = "HTTPS://example.com:65535/";
        assertTrue(draft.validWebsite());
    }

    @Test public void invalidAuthorityOrSchemeCannotBecomeAPreviewLink() {
        RestaurantSubmission draft = new RestaurantSubmission();
        for (String invalid : new String[]{"https://example.com:0", "https://example.com:65536",
                "https://example.com:/menu", "https://example.com:abc",
                "https://name@example.com", "ftp://example.com", "javascript:alert(1)", "https://"}) {
            draft.website = invalid;
            assertFalse(invalid, draft.validWebsite());
        }
    }
}
