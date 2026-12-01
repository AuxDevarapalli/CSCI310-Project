package com.team04.splitsmart.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

import android.app.Activity;
import android.app.Dialog;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.drawable.BitmapDrawable;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.test.core.app.ApplicationProvider;

import com.google.android.material.appbar.MaterialToolbar;
import com.team04.splitsmart.R;
import com.team04.splitsmart.data.FakeRepositories.FakeAuth;
import com.team04.splitsmart.data.FakeRepositories.FakeGroups;
import com.team04.splitsmart.data.FakeRepositories.FakeReceipts;
import com.team04.splitsmart.data.FakeRepositories.FakeReminders;
import com.team04.splitsmart.data.FakeRepositories.FakeTransactions;
import com.team04.splitsmart.data.FakeRepositories.FakeUsers;
import com.team04.splitsmart.logic.validation.DateProvider;
import com.team04.splitsmart.model.Category;
import com.team04.splitsmart.model.Expense;
import com.team04.splitsmart.model.Group;
import com.team04.splitsmart.model.Receipt;
import com.team04.splitsmart.model.Share;
import com.team04.splitsmart.model.SplitMethod;
import com.team04.splitsmart.model.User;
import com.team04.splitsmart.viewmodel.AppContainer;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowDialog;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Arrays;

/**
 * Project 2.5: the receipt screens (expense details, full-screen viewer, expense form) on the
 * JVM with in-memory repositories and real JPEG images, plus the real compression pipeline.
 * Screenshots go to {@code app/build/outputs/screens/}.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = TestSplitSmartApp.class, sdk = 35, qualifiers = "w393dp-h852dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ReceiptScreensTest {
    private static final String GROUP = "g1";

    private final User alice = new User("alice", "Alice Chen", "alice@usc.edu", "1111111111");
    private final User bob = new User("bob", "Bob Lee", "bob@usc.edu", "2222222222");
    private final Group dinnerClub = new Group(GROUP, "Dinner Club", "", "bob",
            Arrays.asList("alice", "bob"), 1);
    private final Expense dinner = new Expense("e1", GROUP, "alice", "2026-12-01", 5,
            "Birthday dinner", "Pizza night", 4250, Category.FOOD, "alice", SplitMethod.EQUAL,
            Arrays.asList(new Share("alice", 2125), new Share("bob", 2125)));
    private FakeReceipts receipts;

    @Before
    public void makeScreenshotFolder() {
        new File("build/outputs/screens").mkdirs();
    }

    private void install(String uid, Receipt... existing) {
        receipts = new FakeReceipts(existing);
        TestSplitSmartApp app = ApplicationProvider.getApplicationContext();
        app.setContainer(new AppContainer(new FakeAuth(uid), new FakeUsers(alice, bob),
                new FakeGroups(dinnerClub),
                new FakeTransactions().with(GROUP, Arrays.asList(dinner)), new FakeReminders(),
                receipts, new DateProvider()));
    }

    /** A JPEG that looks like a till receipt, so screenshots show something realistic. */
    private static byte[] fakeReceiptJpeg(String store, String total) {
        Bitmap bitmap = Bitmap.createBitmap(600, 900, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        canvas.drawColor(Color.rgb(250, 248, 240));
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(Color.rgb(40, 40, 40));
        paint.setTextSize(44);
        paint.setFakeBoldText(true);
        canvas.drawText(store, 60, 110, paint);
        paint.setFakeBoldText(false);
        paint.setTextSize(30);
        String[] lines = {"2 x Large pizza     32.00", "1 x Garlic knots     6.50",
                "Soda x 2            3.75", "--------------------------",
                "TOTAL              " + total, "", "Thank you!"};
        for (int i = 0; i < lines.length; i++) {
            canvas.drawText(lines[i], 60, 220 + i * 60, paint);
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out);
        return out.toByteArray();
    }

    private Receipt receipt(String id, long createdAt) {
        byte[] jpeg = fakeReceiptJpeg("TROJAN SLICE", "42.25");
        return new Receipt(id, GROUP, "e1", "alice", createdAt, 600, 900, jpeg);
    }

    @Test
    public void expenseDetailsShowReceiptsToEveryMemberAndOpenTheViewer() throws IOException {
        long now = System.currentTimeMillis();
        install("bob", receipt("r1", now - 60_000L), receipt("r2", now));
        Activity details = Robolectric.buildActivity(TransactionDetailActivity.class,
                TransactionDetailActivity.newIntent(ApplicationProvider.getApplicationContext(),
                        GROUP, "e1")).setup().get();
        idle();
        assertEquals(View.VISIBLE,
                details.findViewById(R.id.detail_receipts_section).getVisibility());
        assertEquals("Receipts (2)", text(details, R.id.detail_receipts_title));
        ViewGroup row = details.findViewById(R.id.detail_receipts);
        assertEquals(2, row.getChildCount());
        ImageView first = row.getChildAt(0).findViewById(R.id.receipt_thumbnail);
        assertNotNull(((BitmapDrawable) first.getDrawable()).getBitmap());
        assertEquals(View.GONE,
                row.getChildAt(0).findViewById(R.id.receipt_remove).getVisibility());
        screenshot(details.getWindow().getDecorView(), "7-expense-details-receipts");

        first.performClick();
        Intent open = shadowOf(details).getNextStartedActivity();
        assertEquals(ReceiptViewerActivity.class.getName(), open.getComponent().getClassName());
    }

    @Test
    public void theViewerShowsTheReceiptAndLetsTheUploaderDeleteIt() throws IOException {
        install("alice", receipt("r1", System.currentTimeMillis()));
        Activity viewer = Robolectric.buildActivity(ReceiptViewerActivity.class,
                ReceiptViewerActivity.newIntent(ApplicationProvider.getApplicationContext(),
                        GROUP, "r1")).setup().get();
        // The photo is decoded on a background thread, then posted to the main thread.
        for (int i = 0; i < 50 && ((ImageView) viewer.findViewById(R.id.receipt_image))
                .getDrawable() == null; i++) {
            sleep();
            idle();
        }
        ZoomImageView image = viewer.findViewById(R.id.receipt_image);
        assertNotNull(image.getDrawable());
        MaterialToolbar toolbar = viewer.findViewById(R.id.toolbar);
        assertTrue(toolbar.getSubtitle().toString().startsWith("Added by You"));
        assertTrue(toolbar.getMenu().findItem(R.id.action_delete_receipt).isVisible());
        screenshot(viewer.getWindow().getDecorView(), "8-receipt-viewer");

        toolbar.getMenu().performIdentifierAction(R.id.action_delete_receipt, 0);
        idle();
        Dialog confirm = ShadowDialog.getLatestDialog();
        ((AlertDialog) confirm).getButton(AlertDialog.BUTTON_POSITIVE).performClick();
        idle();
        assertTrue(receipts.stored.isEmpty());
        assertTrue(viewer.isFinishing());
    }

    @Test
    public void theExpenseFormShowsAttachedReceiptsAndOffersCameraOrGallery() throws IOException {
        install("alice", receipt("r1", System.currentTimeMillis()));
        Activity form = Robolectric.buildActivity(ExpenseFormActivity.class,
                ExpenseFormActivity.newEditIntent(ApplicationProvider.getApplicationContext(),
                        GROUP, "e1")).setup().get();
        idle();
        ViewGroup row = form.findViewById(R.id.expense_receipts);
        assertEquals(1, row.getChildCount());
        assertEquals(View.VISIBLE,
                row.getChildAt(0).findViewById(R.id.receipt_remove).getVisibility());
        View receiptsSection = form.findViewById(R.id.expense_add_receipt);
        form.findViewById(R.id.expense_scroll).scrollTo(0, receiptsSection.getTop());
        idle();
        screenshot(form.getWindow().getDecorView(), "9-expense-form-receipts");

        receiptsSection.performClick();
        idle();
        Dialog chooser = ShadowDialog.getLatestDialog();
        assertNotNull(chooser);
        assertTrue(chooser.isShowing());
        screenshot(chooser.getWindow().getDecorView(), "10-add-receipt-chooser");

        row.getChildAt(0).findViewById(R.id.receipt_remove).performClick();
        idle();
        assertEquals(0, row.getChildCount());
        assertEquals(1, receipts.stored.size());   // only deleted when the expense is saved
    }

    @Test
    public void bigPhotosAreScaledAndCompressedUnderTheLimit() throws IOException {
        // A 12-megapixel photo full of detail compresses badly, so it must also be scaled.
        Bitmap photo = Bitmap.createBitmap(4000, 3000, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(photo);
        Paint paint = new Paint();
        java.util.Random random = new java.util.Random(7);
        for (int i = 0; i < 20000; i++) {
            paint.setColor(Color.rgb(random.nextInt(256), random.nextInt(256),
                    random.nextInt(256)));
            canvas.drawRect(random.nextInt(4000), random.nextInt(3000), random.nextInt(4000),
                    random.nextInt(3000), paint);
        }
        ReceiptImages.Prepared prepared = ReceiptImages.compress(photo);
        assertTrue(prepared.jpeg.length <= Receipt.MAX_IMAGE_BYTES);
        assertTrue(Math.max(prepared.width, prepared.height) <= ReceiptImages.MAX_EDGE);
        assertEquals(4 / 3f, prepared.width / (float) prepared.height, 0.01f);
        Bitmap thumbnail = ReceiptImages.thumbnail(prepared.jpeg);
        assertNotNull(thumbnail);
        assertTrue(Math.max(thumbnail.getWidth(), thumbnail.getHeight())
                >= ReceiptImages.THUMBNAIL_EDGE);
        assertEquals(null, ReceiptImages.thumbnail(new byte[]{1, 2, 3}));
    }

    // ---- Helpers ----

    private static void idle() {
        shadowOf(Looper.getMainLooper()).idle();
    }

    private static void sleep() {
        try {
            Thread.sleep(20);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static String text(Activity activity, int id) {
        return ((TextView) activity.findViewById(id)).getText().toString();
    }

    private static void screenshot(View root, String name) throws IOException {
        if (root.getWidth() == 0 || root.getHeight() == 0) {
            return;
        }
        Bitmap bitmap = Bitmap.createBitmap(root.getWidth(), root.getHeight(),
                Bitmap.Config.ARGB_8888);
        root.draw(new Canvas(bitmap));
        try (FileOutputStream out = new FileOutputStream(
                new File("build/outputs/screens", name + ".png"))) {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
        }
    }
}
