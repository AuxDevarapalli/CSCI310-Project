package com.team04.splitsmart.viewmodel;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;

import com.team04.splitsmart.data.FakeRepositories.FakeAuth;
import com.team04.splitsmart.data.FakeRepositories.FakeGroups;
import com.team04.splitsmart.data.FakeRepositories.FakeReceipts;
import com.team04.splitsmart.data.FakeRepositories.FakeTransactions;
import com.team04.splitsmart.data.FakeRepositories.FakeUsers;
import com.team04.splitsmart.logic.split.SplitCalculator;
import com.team04.splitsmart.logic.validation.DateProvider;
import com.team04.splitsmart.logic.validation.InputValidator;
import com.team04.splitsmart.model.Category;
import com.team04.splitsmart.model.Expense;
import com.team04.splitsmart.model.Group;
import com.team04.splitsmart.model.Receipt;
import com.team04.splitsmart.model.Share;
import com.team04.splitsmart.model.SplitMethod;
import com.team04.splitsmart.model.User;

import org.junit.Rule;
import org.junit.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.List;

/**
 * Project 2.5: receipt photos through the ViewModels with in-memory repositories: attaching
 * them while creating or editing an expense, viewing them on the expense details, and who may
 * delete them.
 */
public class ReceiptViewModelsTest {
    @Rule
    public InstantTaskExecutorRule instantLiveData = new InstantTaskExecutorRule();

    private static final long NOW = Instant.parse("2026-12-01T20:00:00Z").toEpochMilli();
    private static final String GROUP = "g1";
    private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, 9, 9, (byte) 0xFF, (byte) 0xD9};

    private final User alice = new User("alice", "Alice", "alice@usc.edu", "1111111111");
    private final User bob = new User("bob", "Bob", "bob@usc.edu", "2222222222");
    private final User carol = new User("carol", "Carol", "carol@usc.edu", "3333333333");
    // Carol owns the group; Alice created the dinner expense.
    private final Group group = new Group(GROUP, "Dinner Club", "", "carol",
            Arrays.asList("alice", "bob", "carol"), 1);
    private final Expense dinner = new Expense("e1", GROUP, "alice", "2026-12-01", 5, "",
            "Dinner", 3000, Category.FOOD, "alice", SplitMethod.EQUAL,
            Arrays.asList(new Share("alice", 1500), new Share("bob", 1500)));
    private final DateProvider dates =
            new DateProvider(Clock.fixed(Instant.ofEpochMilli(NOW), ZoneId.of("UTC")));

    private static Receipt stored(String id, String uploader, long createdAt) {
        return new Receipt(id, GROUP, "e1", uploader, createdAt, 1200, 1600, JPEG);
    }

    private ExpenseViewModel form(String uid, FakeTransactions transactions,
                                  FakeReceipts receipts, String expenseId) {
        ExpenseViewModel viewModel = new ExpenseViewModel(new FakeAuth(uid), new FakeGroups(group),
                new FakeUsers(alice, bob, carol), transactions, receipts, new SplitCalculator(),
                new InputValidator(), dates);
        viewModel.init(GROUP, expenseId);
        return viewModel;
    }

    // ---- Attaching receipts on the expense form ----

    @Test
    public void receiptsPickedForANewExpenseAreStoredWithItAfterSaving() {
        FakeTransactions transactions = new FakeTransactions();
        FakeReceipts receipts = new FakeReceipts();
        ExpenseViewModel viewModel = form("alice", transactions, receipts, null);
        viewModel.setTotal("30.00");
        viewModel.toggleParticipant("bob", true);

        viewModel.startReceiptPreparation();
        viewModel.finishReceiptPreparation(JPEG, 1200, 1600, null);
        viewModel.finishReceiptPreparation(JPEG, 800, 600, null);
        assertEquals(2, viewModel.getReceipts().getValue().size());
        assertTrue(receipts.stored.isEmpty());   // nothing is uploaded before Save

        viewModel.save("Dinner", Category.FOOD, "");

        assertEquals(1, transactions.adds);
        assertEquals(2, receipts.stored.size());
        Receipt first = receipts.stored.get(0);
        assertEquals("new-expense-1", first.getTransactionId());
        assertEquals("alice", first.getUploaderId());
        assertEquals(GROUP, first.getGroupId());
        assertEquals(NOW, first.getCreatedAt());
        assertEquals(1200, first.getWidth());
        assertNotNull(viewModel.getSaved().getValue());
    }

    @Test
    public void editingShowsStoredReceiptsAndSavesRemovalsAndAdditions() {
        FakeTransactions transactions = new FakeTransactions().with(GROUP, Arrays.asList(dinner));
        FakeReceipts receipts = new FakeReceipts(stored("r1", "alice", 1), stored("r2", "alice", 2));
        ExpenseViewModel viewModel = form("alice", transactions, receipts, "e1");
        List<ReceiptDraft> drafts = viewModel.getReceipts().getValue();
        assertEquals(2, drafts.size());
        assertTrue(drafts.get(0).isSaved());

        viewModel.removeReceipt("r1");
        viewModel.finishReceiptPreparation(JPEG, 640, 480, null);
        assertEquals(2, viewModel.getReceipts().getValue().size());
        assertEquals(2, receipts.stored.size());   // still untouched before Save

        viewModel.save("Dinner", Category.FOOD, "");

        assertEquals(1, transactions.updates);
        assertEquals(Arrays.asList("r1"), receipts.deletedIds);
        List<Receipt> now = receipts.forExpense("e1");
        assertEquals(2, now.size());
        assertEquals("r2", now.get(0).getId());
        assertEquals(640, now.get(1).getWidth());
        assertNotNull(viewModel.getSaved().getValue());
    }

    @Test
    public void aFailedUploadKeepsTheFormOpenAndSaveRetriesWithoutADuplicateExpense() {
        FakeTransactions transactions = new FakeTransactions();
        FakeReceipts receipts = new FakeReceipts();
        ExpenseViewModel viewModel = form("alice", transactions, receipts, null);
        viewModel.setTotal("30.00");
        viewModel.toggleParticipant("bob", true);
        viewModel.finishReceiptPreparation(JPEG, 100, 100, null);
        receipts.failNextWrite = true;

        viewModel.save("Dinner", Category.FOOD, "");
        assertNull(viewModel.getSaved().getValue());
        assertTrue(viewModel.getError().getValue().peekContent()
                .startsWith("The expense was saved, but a receipt could not be"));
        assertTrue(receipts.stored.isEmpty());

        viewModel.save("Dinner", Category.FOOD, "");
        assertEquals(1, transactions.adds);       // the expense was not added twice
        assertEquals(1, transactions.updates);
        assertEquals(1, receipts.stored.size());
        assertNotNull(viewModel.getSaved().getValue());
    }

    @Test
    public void atMostFiveReceiptsAndUnreadablePhotosAreRefused() {
        ExpenseViewModel viewModel = form("alice", new FakeTransactions(), new FakeReceipts(),
                null);
        for (int i = 0; i < Receipt.MAX_PER_EXPENSE; i++) {
            viewModel.finishReceiptPreparation(JPEG, 10, 10, null);
        }
        assertFalse(viewModel.canAddReceipt());
        viewModel.finishReceiptPreparation(JPEG, 10, 10, null);
        assertEquals(Receipt.MAX_PER_EXPENSE, viewModel.getReceipts().getValue().size());
        assertTrue(viewModel.getError().getValue().getContentIfNotHandled().contains("up to 5"));

        viewModel.finishReceiptPreparation(null, 0, 0, "Could not read that photo.");
        assertEquals("Could not read that photo.",
                viewModel.getError().getValue().getContentIfNotHandled());
        assertFalse(viewModel.getPreparingReceipt().getValue());
    }

    @Test
    public void saveWaitsForAPhotoThatIsStillLoading() {
        FakeTransactions transactions = new FakeTransactions();
        ExpenseViewModel viewModel = form("alice", transactions, new FakeReceipts(), null);
        viewModel.setTotal("30.00");
        viewModel.toggleParticipant("bob", true);
        viewModel.startReceiptPreparation();
        viewModel.save("Dinner", Category.FOOD, "");
        assertEquals(0, transactions.adds);
        assertTrue(viewModel.getError().getValue().peekContent().contains("finish loading"));
    }

    // ---- Viewing receipts on the expense details ----

    private TransactionDetailViewModel details(String uid, FakeReceipts receipts) {
        TransactionDetailViewModel viewModel = new TransactionDetailViewModel(new FakeAuth(uid),
                new FakeGroups(group), new FakeUsers(alice, bob, carol),
                new FakeTransactions().with(GROUP, Arrays.asList(dinner)), receipts);
        viewModel.load(GROUP, "e1");
        return viewModel;
    }

    @Test
    public void everyMemberSeesTheReceiptsOfAnExpense() {
        FakeReceipts receipts = new FakeReceipts(stored("r2", "alice", 2), stored("r1", "alice", 1));
        TransactionDetailViewModel viewModel = details("bob", receipts);
        List<Receipt> shown = viewModel.getReceipts().getValue();
        assertEquals(2, shown.size());
        assertEquals("r1", shown.get(0).getId());
    }

    @Test
    public void onlyTheUploaderTheExpenseCreatorOrTheOwnerMayDeleteAReceipt() {
        Receipt receipt = stored("r1", "alice", 1);
        FakeReceipts receipts = new FakeReceipts(receipt);
        assertTrue(details("alice", receipts).canDeleteReceipt(receipt));   // uploader, creator
        assertTrue(details("carol", receipts).canDeleteReceipt(receipt));   // group owner
        TransactionDetailViewModel bobsView = details("bob", receipts);
        assertFalse(bobsView.canDeleteReceipt(receipt));

        bobsView.deleteReceipt(receipt);
        assertEquals(1, receipts.stored.size());
        assertNotNull(bobsView.getError().getValue());

        TransactionDetailViewModel ownersView = details("carol", receipts);
        ownersView.deleteReceipt(receipt);
        assertTrue(receipts.stored.isEmpty());
        assertTrue(ownersView.getReceipts().getValue().isEmpty());
        assertEquals("Receipt deleted", ownersView.getInfo().getValue().getContentIfNotHandled());
    }

    // ---- Full-screen viewer ----

    private ReceiptViewModel viewer(String uid, FakeReceipts receipts) {
        ReceiptViewModel viewModel = new ReceiptViewModel(new FakeAuth(uid), new FakeGroups(group),
                new FakeUsers(alice, bob, carol),
                new FakeTransactions().with(GROUP, Arrays.asList(dinner)), receipts);
        viewModel.load(GROUP, "r1");
        return viewModel;
    }

    @Test
    public void theViewerShowsWhoAttachedTheReceiptAndWhoMayDeleteIt() {
        FakeReceipts receipts = new FakeReceipts(stored("r1", "alice", 1));
        ReceiptViewModel bobsViewer = viewer("bob", receipts);
        assertEquals("r1", bobsViewer.getReceipt().getValue().getId());
        assertEquals("Alice", bobsViewer.getUploaderName().getValue());
        assertFalse(bobsViewer.getCanDelete().getValue());

        assertEquals("You", viewer("alice", receipts).getUploaderName().getValue());
        assertTrue(viewer("carol", receipts).getCanDelete().getValue());

        ReceiptViewModel alicesViewer = viewer("alice", receipts);
        alicesViewer.delete();
        assertTrue(receipts.stored.isEmpty());
        assertNotNull(alicesViewer.getDeleted().getValue());
    }

    @Test
    public void aDeletedReceiptShowsAClearMessage() {
        ReceiptViewModel viewModel = viewer("bob", new FakeReceipts());
        assertEquals("This receipt no longer exists.", viewModel.getLoadError().getValue());
    }
}
