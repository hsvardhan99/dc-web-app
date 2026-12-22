package com.Test.networking;

import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import com.Base.TwoUserBase;
import com.Page.App_Page;
import com.Page.Networking_Page;

/*
 * Negative scenario for "Open to networking", seen by the other user:
 * when user 1 is not open to networking, user 2 does not find user 1 in
 * Networking. Positive first (user 2 finds user 1 while the switch is on).
 * The switch is always put back.
 */
public class Test_049_OpenToNetworkingTwoUsers extends TwoUserBase {

    private boolean user2FindsUser1() {

        Networking_Page net2 = new Networking_Page(driver2);

        net2.open();
        net2.search(user1Name);

        return net2.getVisibleNames().contains(user1Name);
    }

    private void setOpen(App_Page app1, Networking_Page net1, boolean on) {

        net1.open();

        if (app1.isOpenToNetworking() != on) {
            app1.clickOpenToNetworking();
            App_Page.sleep(2500);
        }
    }

    @Test
    public void verifyClosedToNetworkingHidesUserFromOthers() {

        Networking_Page net1 = new Networking_Page(driver);
        App_Page app1 = new App_Page(driver);

        net1.open();

        boolean original = app1.isOpenToNetworking();

        SoftAssert softAssert = new SoftAssert();

        try {
            setOpen(app1, net1, true);

            softAssert.assertTrue(user2FindsUser1(), "With 'Open to networking' on, user 2 cannot find user 1.");

            setOpen(app1, net1, false);

            boolean found = user2FindsUser1();

            System.out.println("With 'Open to networking' off, user 2 finds user 1: " + found);

            softAssert.assertFalse(found, "With 'Open to networking' off, user 2 still finds user 1 in Networking.");

        } finally {
            setOpen(app1, net1, original);
        }

        net1.open();

        softAssert.assertEquals(app1.isOpenToNetworking(), original, "'Open to networking' was not put back.");

        softAssert.assertAll();
    }
}
