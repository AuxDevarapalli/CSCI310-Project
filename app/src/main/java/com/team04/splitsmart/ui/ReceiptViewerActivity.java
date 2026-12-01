package com.team04.splitsmart.ui;

import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.format.DateUtils;
import android.view.MenuItem;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.core.view.WindowCompat;

import com.google.android.material.appbar.MaterialToolbar;
import com.team04.splitsmart.R;
import com.team04.splitsmart.model.Receipt;
import com.team04.splitsmart.viewmodel.ReceiptViewModel;

/**
 * Full-screen view of one receipt photo (Project 2.5). Any member of the group can open it and
 * zoom in to read it; its uploader, the expense's creator and the group owner can delete it.
 */
public class ReceiptViewerActivity extends BaseActivity {
    private static final String EXTRA_GROUP_ID = "groupId";
    private static final String EXTRA_RECEIPT_ID = "receiptId";

    private ReceiptViewModel viewModel;
    private MaterialToolbar toolbar;
    private ZoomImageView image;
    private MenuItem deleteItem;
    private String shownReceiptId;

    public static Intent newIntent(Context context, String groupId, String receiptId) {
        return new Intent(context, ReceiptViewerActivity.class)
                .putExtra(EXTRA_GROUP_ID, groupId)
                .putExtra(EXTRA_RECEIPT_ID, receiptId);
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!ensureSignedIn()) {
            return;
        }
        String groupId = getIntent().getStringExtra(EXTRA_GROUP_ID);
        String receiptId = getIntent().getStringExtra(EXTRA_RECEIPT_ID);
        if (groupId == null || receiptId == null) {
            finish();
            return;
        }
        setContentWithInsets(R.layout.activity_receipt_viewer);
        // Light status bar icons on the black background.
        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView())
                .setAppearanceLightStatusBars(false);
        viewModel = obtainViewModel(ReceiptViewModel.class);

        toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());
        deleteItem = toolbar.getMenu().findItem(R.id.action_delete_receipt);
        toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_delete_receipt) {
                new ConfirmDialog(this, getString(R.string.confirm_delete_receipt_title),
                        getString(R.string.confirm_delete_receipt_message),
                        getString(R.string.action_delete), viewModel::delete).show();
                return true;
            }
            return false;
        });
        image = findViewById(R.id.receipt_image);
        TextView error = findViewById(R.id.receipt_error);
        View progress = findViewById(R.id.receipt_progress);

        viewModel.getReceipt().observe(this, this::showReceipt);
        viewModel.getUploaderName().observe(this, name -> renderSubtitle());
        viewModel.getCanDelete().observe(this,
                allowed -> deleteItem.setVisible(Boolean.TRUE.equals(allowed)));
        viewModel.getLoading().observe(this,
                loading -> UiUtils.setVisible(progress, Boolean.TRUE.equals(loading)));
        viewModel.getLoadError().observe(this, message -> {
            UiUtils.setVisible(error, message != null);
            error.setText(message);
        });
        viewModel.getDeleted().observe(this, event -> {
            if (event.getContentIfNotHandled() != null) {
                Toast.makeText(this, R.string.message_receipt_deleted, Toast.LENGTH_SHORT).show();
                finish();
            }
        });
        observeMessages(viewModel);
        viewModel.load(groupId, receiptId);
    }

    private void showReceipt(Receipt receipt) {
        renderSubtitle();
        if (receipt == null || receipt.getId().equals(shownReceiptId)) {
            return;
        }
        shownReceiptId = receipt.getId();
        byte[] jpeg = receipt.getImage();
        Handler main = new Handler(Looper.getMainLooper());
        new Thread(() -> {
            Bitmap bitmap = ReceiptImages.full(jpeg);
            main.post(() -> {
                if (!isDestroyed()) {
                    image.setImageBitmap(bitmap);
                }
            });
        }, "receipt-viewer").start();
    }

    private void renderSubtitle() {
        Receipt receipt = viewModel.getReceipt().getValue();
        String name = viewModel.getUploaderName().getValue();
        if (receipt == null || name == null) {
            return;
        }
        String when = DateUtils.formatDateTime(this, receipt.getCreatedAt(),
                DateUtils.FORMAT_SHOW_DATE | DateUtils.FORMAT_ABBREV_MONTH);
        toolbar.setSubtitle(getString(R.string.receipt_added_by, name, when));
    }
}
