// Security-rule tests for firestore.rules (design section 5.3, NFR 4).
// Documents are shaped exactly like the Android app writes them (see FirestoreMapper.java).
// Run from this folder:  npm install && npm test   (starts the Firestore emulator)
import { readFileSync } from 'node:fs';
import { after, before, beforeEach, describe, test } from 'node:test';
import {
  assertFails,
  assertSucceeds,
  initializeTestEnvironment,
} from '@firebase/rules-unit-testing';
import {
  arrayRemove,
  arrayUnion,
  Bytes,
  collection,
  deleteDoc,
  deleteField,
  doc,
  getDoc,
  getDocs,
  query,
  runTransaction,
  setDoc,
  updateDoc,
  where,
  writeBatch,
} from 'firebase/firestore';

const ALICE = 'alice';
const BOB = 'bob';
const CAROL = 'carol';
const GROUP = 'group1';

let env;

const as = (uid) => env.authenticatedContext(uid, { email: `${uid}@usc.edu` }).firestore();
const anonymous = () => env.unauthenticatedContext().firestore();
const seed = (write) => env.withSecurityRulesDisabled((context) => write(context.firestore()));

const user = (uid, extra = {}) => ({
  name: uid[0].toUpperCase() + uid.slice(1),
  uscEmail: `${uid}@usc.edu`,
  uscId: '1234567890',
  createdAt: 1,
  ...extra,
});
const group = (owner, members = [owner]) => ({
  name: 'Roommates',
  description: 'Apartment 4B',
  ownerId: owner,
  memberIds: members,
  createdAt: 1,
});
const share = (uid, cents, percentBasisPoints = 0) => ({
  participantId: uid,
  amountCents: cents,
  percentBasisPoints,
});
const expense = (creator, payer, shares, extra = {}) => ({
  type: 'EXPENSE',
  creatorId: creator,
  date: '2026-10-29',
  createdAt: 1,
  updatedAt: 1,
  note: '',
  title: 'Groceries',
  totalCents: shares.reduce((sum, s) => sum + s.amountCents, 0),
  category: 'FOOD',
  payerId: payer,
  splitMethod: 'EQUAL',
  shares,
  participantIds: shares.map((s) => s.participantId),
  ...extra,
});
const settlement = (payer, receiver, cents, extra = {}) => ({
  type: 'SETTLEMENT',
  creatorId: payer,
  date: '2026-10-29',
  createdAt: 2,
  updatedAt: 2,
  note: 'Venmo',
  payerId: payer,
  receiverId: receiver,
  amountCents: cents,
  ...extra,
});

const txDoc = (db, id) => doc(db, 'groups', GROUP, 'transactions', id);

before(async () => {
  env = await initializeTestEnvironment({
    projectId: 'demo-splitsmart',
    firestore: { rules: readFileSync(new URL('../firestore.rules', import.meta.url), 'utf8') },
  });
});

after(async () => {
  await env.cleanup();
});

beforeEach(async () => {
  await env.clearFirestore();
});

describe('users/{uid} (FR 1.1 - 1.3)', () => {
  test('a user can create their own valid profile', async () => {
    await assertSucceeds(setDoc(doc(as(ALICE), 'users', ALICE), user(ALICE)));
  });

  test('profiles need a USC email that matches the login, a 10-digit USC ID and no extra fields', async () => {
    const db = as(ALICE);
    await assertFails(setDoc(doc(db, 'users', ALICE), user(ALICE, { uscEmail: 'alice@gmail.com' })));
    await assertFails(setDoc(doc(db, 'users', ALICE), user(ALICE, { uscEmail: 'bob@usc.edu' })));
    await assertFails(setDoc(doc(db, 'users', ALICE), user(ALICE, { uscId: '123456789' })));
    await assertFails(setDoc(doc(db, 'users', ALICE), user(ALICE, { isAdmin: true })));
  });

  test("nobody can create someone else's profile", async () => {
    await assertFails(setDoc(doc(as(BOB), 'users', ALICE), user(ALICE)));
  });

  test('only the name can be updated; USC email and USC ID are locked', async () => {
    await seed((db) => setDoc(doc(db, 'users', ALICE), user(ALICE)));
    const db = as(ALICE);
    await assertSucceeds(updateDoc(doc(db, 'users', ALICE), { name: 'Alice Trojan' }));
    await assertFails(updateDoc(doc(db, 'users', ALICE), { uscEmail: 'other@usc.edu' }));
    await assertFails(updateDoc(doc(db, 'users', ALICE), { uscId: '0987654321' }));
    await assertFails(updateDoc(doc(as(BOB), 'users', ALICE), { name: 'Hacked' }));
  });

  test('signed-in users can read profiles (to show names and add members); guests cannot', async () => {
    await seed((db) => setDoc(doc(db, 'users', ALICE), user(ALICE)));
    await assertSucceeds(getDoc(doc(as(BOB), 'users', ALICE)));
    await assertSucceeds(getDocs(query(collection(as(BOB), 'users'),
      where('uscEmail', '==', 'alice@usc.edu'))));
    await assertFails(getDoc(doc(anonymous(), 'users', ALICE)));
  });
});

describe('uscIds/{uscId} (FR 1.2)', () => {
  test('registration reserves the USC ID and writes the profile in one transaction', async () => {
    const db = as(ALICE);
    await assertSucceeds(runTransaction(db, async (transaction) => {
      const reserved = await transaction.get(doc(db, 'uscIds', '1234567890'));
      if (reserved.exists()) throw new Error('taken');
      transaction.set(doc(db, 'uscIds', '1234567890'), { uid: ALICE });
      transaction.set(doc(db, 'users', ALICE), user(ALICE));
    }));
  });

  test('a USC ID that is already reserved cannot be claimed again', async () => {
    await seed((db) => setDoc(doc(db, 'uscIds', '1234567890'), { uid: ALICE }));
    await assertFails(setDoc(doc(as(BOB), 'uscIds', '1234567890'), { uid: BOB }));
  });

  test('a reservation must point at the caller and the id must be 10 digits', async () => {
    await assertFails(setDoc(doc(as(BOB), 'uscIds', '1111111111'), { uid: ALICE }));
    await assertFails(setDoc(doc(as(BOB), 'uscIds', '12345'), { uid: BOB }));
  });

  test('reservations cannot be listed', async () => {
    await assertFails(getDocs(collection(as(ALICE), 'uscIds')));
  });
});

describe('groups/{groupId} (FR 1.4 - 1.7)', () => {
  test('the creator becomes the owner and only member', async () => {
    await assertSucceeds(setDoc(doc(as(ALICE), 'groups', GROUP), group(ALICE)));
    await assertFails(setDoc(doc(as(ALICE), 'groups', 'g2'), group(BOB, [BOB])));
    await assertFails(setDoc(doc(as(ALICE), 'groups', 'g3'), group(ALICE, [ALICE, BOB])));
  });

  test('only members can read a group (NFR 4)', async () => {
    await seed((db) => setDoc(doc(db, 'groups', GROUP), group(ALICE, [ALICE, BOB])));
    await assertSucceeds(getDoc(doc(as(BOB), 'groups', GROUP)));
    await assertFails(getDoc(doc(as(CAROL), 'groups', GROUP)));
  });

  test("a member's group list query is allowed; listing every group is not", async () => {
    await seed((db) => setDoc(doc(db, 'groups', GROUP), group(ALICE, [ALICE, BOB])));
    const db = as(BOB);
    await assertSucceeds(getDocs(query(collection(db, 'groups'),
      where('memberIds', 'array-contains', BOB))));
    await assertFails(getDocs(collection(db, 'groups')));
  });

  test('reading a deleted group is allowed so the app can say it was deleted', async () => {
    await assertSucceeds(getDoc(doc(as(BOB), 'groups', 'gone')));
  });

  test('only the owner can set or remove a bounded group photo', async () => {
    const owner = doc(as(ALICE), 'groups', GROUP);
    const member = doc(as(BOB), 'groups', GROUP);
    const outsider = doc(as(CAROL), 'groups', GROUP);
    await seed((db) => setDoc(doc(db, 'groups', GROUP), group(ALICE, [ALICE, BOB])));
    const photo = Bytes.fromUint8Array(new Uint8Array([1, 2, 3]));

    await assertFails(updateDoc(member, { photo }));
    await assertFails(updateDoc(owner, { photo: 'not bytes' }));
    await assertFails(updateDoc(owner, { photo: Bytes.fromUint8Array(new Uint8Array(0)) }));
    await assertFails(updateDoc(owner, { photo: Bytes.fromUint8Array(new Uint8Array(32769)) }));
    await assertSucceeds(updateDoc(owner, { photo }));
    await assertSucceeds(getDoc(member));
    await assertFails(getDoc(outsider));
    await assertFails(updateDoc(member, { photo: deleteField() }));
    await assertSucceeds(updateDoc(owner, { photo: deleteField() }));
  });

  test('only the owner can edit the group or add members', async () => {
    await seed((db) => setDoc(doc(db, 'groups', GROUP), group(ALICE, [ALICE, BOB])));
    await assertSucceeds(updateDoc(doc(as(ALICE), 'groups', GROUP),
      { name: 'New name', description: 'New description' }));
    await assertSucceeds(updateDoc(doc(as(ALICE), 'groups', GROUP),
      { memberIds: arrayUnion(CAROL) }));
    await assertFails(updateDoc(doc(as(BOB), 'groups', GROUP), { name: 'Not mine' }));
    await assertFails(updateDoc(doc(as(BOB), 'groups', GROUP), { memberIds: arrayUnion('dave') }));
  });

  test('the owner cannot be removed, and ownership only goes to an existing member', async () => {
    await seed((db) => setDoc(doc(db, 'groups', GROUP), group(ALICE, [ALICE, BOB])));
    await assertFails(updateDoc(doc(as(ALICE), 'groups', GROUP), { memberIds: [BOB] }));
    await assertFails(updateDoc(doc(as(ALICE), 'groups', GROUP), { ownerId: CAROL }));
    await assertFails(updateDoc(doc(as(BOB), 'groups', GROUP), { ownerId: BOB }));
    // Transferring ownership may not change anything else at the same time.
    await assertFails(updateDoc(doc(as(ALICE), 'groups', GROUP),
      { ownerId: BOB, memberIds: [BOB] }));
  });

  test('the owner can transfer ownership to another member and stays a member', async () => {
    await seed((db) => setDoc(doc(db, 'groups', GROUP), group(ALICE, [ALICE, BOB])));
    await assertSucceeds(updateDoc(doc(as(ALICE), 'groups', GROUP), { ownerId: BOB }));
    // Alice is no longer the owner, so she can no longer edit the group.
    await assertFails(updateDoc(doc(as(ALICE), 'groups', GROUP), { name: 'Not mine now' }));
    await assertSucceeds(updateDoc(doc(as(BOB), 'groups', GROUP), { name: 'Mine now' }));
  });

  test('the owner can remove another member', async () => {
    await seed((db) => setDoc(doc(db, 'groups', GROUP), group(ALICE, [ALICE, BOB, CAROL])));
    await assertSucceeds(updateDoc(doc(as(ALICE), 'groups', GROUP),
      { memberIds: arrayRemove(BOB) }));
    await assertFails(getDoc(doc(as(BOB), 'groups', GROUP)));
  });

  test('a member can leave, but cannot remove anyone else', async () => {
    await seed((db) => setDoc(doc(db, 'groups', GROUP), group(ALICE, [ALICE, BOB, CAROL])));
    await assertFails(updateDoc(doc(as(BOB), 'groups', GROUP), { memberIds: arrayRemove(CAROL) }));
    await assertFails(updateDoc(doc(as(BOB), 'groups', GROUP), { memberIds: [ALICE] }));
    await assertFails(updateDoc(doc(as(BOB), 'groups', GROUP),
      { memberIds: arrayRemove(BOB), name: 'Bye' }));
    await assertSucceeds(updateDoc(doc(as(BOB), 'groups', GROUP), { memberIds: arrayRemove(BOB) }));
    // The owner cannot "leave" this way; they must transfer ownership first.
    await assertFails(updateDoc(doc(as(ALICE), 'groups', GROUP), { memberIds: [CAROL] }));
  });

  test('only the owner can delete the group, together with all its transactions', async () => {
    await seed(async (db) => {
      await setDoc(doc(db, 'groups', GROUP), group(ALICE, [ALICE, BOB]));
      await setDoc(txDoc(db, 'e1'), expense(BOB, BOB, [share(ALICE, 500), share(BOB, 500)]));
      await setDoc(txDoc(db, 's1'), settlement(ALICE, BOB, 500));
    });
    await assertFails(deleteDoc(doc(as(BOB), 'groups', GROUP)));

    const db = as(ALICE);
    const batch = writeBatch(db);
    batch.delete(txDoc(db, 'e1'));
    batch.delete(txDoc(db, 's1'));
    batch.delete(doc(db, 'groups', GROUP));
    await assertSucceeds(batch.commit());
  });
});

describe('groups/{groupId}/transactions (FR 2.x, FR 5.x)', () => {
  beforeEach(async () => {
    await seed((db) => setDoc(doc(db, 'groups', GROUP), group(ALICE, [ALICE, BOB])));
  });

  test('any member can add a valid expense (FR 2.1)', async () => {
    const db = as(BOB);
    await assertSucceeds(setDoc(txDoc(db, 'e1'),
      expense(BOB, ALICE, [share(ALICE, 1000), share(BOB, 1000)])));
  });

  test('non-members cannot add or read transactions (NFR 4)', async () => {
    await seed((db) => setDoc(txDoc(db, 'e1'), expense(ALICE, ALICE, [share(ALICE, 1), share(BOB, 1)])));
    const db = as(CAROL);
    await assertFails(setDoc(txDoc(db, 'e2'), expense(CAROL, CAROL, [share(CAROL, 1), share(ALICE, 1)])));
    await assertFails(getDoc(txDoc(db, 'e1')));
    await assertFails(getDocs(collection(db, 'groups', GROUP, 'transactions')));
    await assertSucceeds(getDocs(collection(as(BOB), 'groups', GROUP, 'transactions')));
  });

  test('invalid expenses are rejected (FR 2.2, 2.3, 2.6)', async () => {
    const db = as(ALICE);
    // Creator must be the caller.
    await assertFails(setDoc(txDoc(db, 'a'), expense(BOB, ALICE, [share(ALICE, 1), share(BOB, 1)])));
    // Participants must be members.
    await assertFails(setDoc(txDoc(db, 'b'), expense(ALICE, ALICE, [share(ALICE, 1), share(CAROL, 1)])));
    // At least two participants.
    await assertFails(setDoc(txDoc(db, 'c'), expense(ALICE, ALICE, [share(ALICE, 100)])));
    // The payer must participate.
    await assertFails(setDoc(txDoc(db, 'd'), expense(ALICE, ALICE, [share(BOB, 50), share(CAROL, 50)])));
    // Total must be greater than zero.
    await assertFails(setDoc(txDoc(db, 'e'), expense(ALICE, ALICE, [share(ALICE, 0), share(BOB, 0)])));
  });

  test('a payer can record a valid settlement to a group member (FR 5.1, 5.2)', async () => {
    await assertSucceeds(setDoc(txDoc(as(ALICE), 's1'), settlement(ALICE, BOB, 500)));
    // Cannot record a payment to a non-member, to yourself, of $0, or as somebody else.
    await assertFails(setDoc(txDoc(as(ALICE), 's3'), settlement(ALICE, CAROL, 500)));
    await assertFails(setDoc(txDoc(as(ALICE), 's4'), settlement(ALICE, ALICE, 500)));
    await assertFails(setDoc(txDoc(as(ALICE), 's5'), settlement(ALICE, BOB, 0)));
    await assertFails(setDoc(txDoc(as(ALICE), 's6'), settlement(ALICE, BOB, 500, { creatorId: BOB })));
  });

  test('the member who was paid can record the settlement instead (demo checklist)', async () => {
    await assertSucceeds(setDoc(txDoc(as(ALICE), 's1'), settlement(BOB, ALICE, 500, { creatorId: ALICE })));
    // The payer must be a member too.
    await assertFails(setDoc(txDoc(as(ALICE), 's2'), settlement(CAROL, ALICE, 500, { creatorId: ALICE })));
  });

  test('nobody can record a payment between two other members', async () => {
    await seed((db) => setDoc(doc(db, 'groups', GROUP), group(ALICE, [ALICE, BOB, CAROL])));
    await assertFails(setDoc(txDoc(as(CAROL), 's1'), settlement(BOB, ALICE, 500, { creatorId: CAROL })));
    await assertFails(setDoc(txDoc(as(CAROL), 's2'), settlement(ALICE, BOB, 500, { creatorId: CAROL })));
  });

  test('a member can record an expense they are not part of (demo checklist)', async () => {
    await seed((db) => setDoc(doc(db, 'groups', GROUP), group(ALICE, [ALICE, BOB, CAROL])));
    await assertSucceeds(setDoc(txDoc(as(CAROL), 'e1'),
      expense(CAROL, ALICE, [share(ALICE, 1500), share(BOB, 1500)])));
  });

  test('the creator of a receiver-recorded settlement can edit and delete it', async () => {
    await seed((db) => setDoc(txDoc(db, 's1'), settlement(BOB, ALICE, 500, { creatorId: ALICE })));
    await assertSucceeds(updateDoc(txDoc(as(ALICE), 's1'), { amountCents: 300, note: 'Cash' }));
    await assertFails(updateDoc(txDoc(as(BOB), 's1'), { amountCents: 100 }));
    await assertFails(deleteDoc(txDoc(as(BOB), 's1')));
    await assertSucceeds(deleteDoc(txDoc(as(ALICE), 's1')));
  });

  test('a recipient can record and edit a settlement, and a third party cannot record it', async () => {
    const received = settlement(BOB, ALICE, 500, { creatorId: ALICE });
    await assertSucceeds(setDoc(txDoc(as(ALICE), 'received'), received));
    await assertSucceeds(updateDoc(txDoc(as(ALICE), 'received'), { amountCents: 400 }));
    await assertFails(updateDoc(txDoc(as(BOB), 'received'), { amountCents: 300 }));
    await assertFails(setDoc(txDoc(as(ALICE), 'outsider'),
      settlement(CAROL, ALICE, 500, { creatorId: ALICE })));

    await seed((db) => setDoc(doc(db, 'groups', GROUP), group(ALICE, [ALICE, BOB, CAROL])));
    await assertFails(setDoc(txDoc(as(CAROL), 'thirdParty'), { ...received, creatorId: CAROL }));
    await assertSucceeds(deleteDoc(txDoc(as(ALICE), 'received')));
  });

  test('only the creator can edit a transaction (FR 2.7, FR 5.3)', async () => {
    await seed((db) => setDoc(txDoc(db, 'e1'), expense(ALICE, ALICE, [share(ALICE, 500), share(BOB, 500)])));
    const edited = expense(ALICE, ALICE, [share(ALICE, 300), share(BOB, 700)], { title: 'Edited' });
    await assertSucceeds(updateDoc(txDoc(as(ALICE), 'e1'), edited));
    await assertFails(updateDoc(txDoc(as(BOB), 'e1'), { ...edited, title: 'Bob edit' }));
    await assertFails(updateDoc(txDoc(as(ALICE), 'e1'), { creatorId: BOB }));
    await assertFails(updateDoc(txDoc(as(ALICE), 'e1'), settlement(ALICE, BOB, 100)));
  });

  test('only the creator can delete a transaction; other members cannot (FR 2.7, FR 5.3)', async () => {
    await seed(async (db) => {
      await setDoc(txDoc(db, 'bobExpense'), expense(BOB, BOB, [share(ALICE, 500), share(BOB, 500)]));
      await setDoc(txDoc(db, 'bobSettlement'), settlement(BOB, ALICE, 100));
      await setDoc(txDoc(db, 'aliceExpense'), expense(ALICE, ALICE, [share(ALICE, 1), share(BOB, 1)]));
    });
    await assertSucceeds(deleteDoc(txDoc(as(BOB), 'bobSettlement')));
    await assertSucceeds(deleteDoc(txDoc(as(BOB), 'bobExpense')));
    // Bob is a member, but neither the creator nor the owner of this one.
    await assertFails(deleteDoc(txDoc(as(BOB), 'aliceExpense')));
  });
});

// ---- Project 2.5: in-app payment reminders ----

// Shaped like FirestoreMapper.reminderToMap writes them.
const reminder = (sender, recipient, extra = {}) => ({
  groupId: GROUP,
  groupName: 'Roommates',
  senderId: sender,
  recipientId: recipient,
  amountCents: 1100,
  message: 'Venmo me when you can',
  createdAt: 3,
  read: false,
  ...extra,
});
const reminderDoc = (db, id) => doc(db, 'reminders', id);

describe('reminders/{id} (Project 2.5: in-app payment reminders)', () => {
  beforeEach(async () => {
    await seed((db) => setDoc(doc(db, 'groups', GROUP), group(ALICE, [ALICE, BOB])));
  });

  test('a member can remind another member of the same group', async () => {
    await assertSucceeds(setDoc(reminderDoc(as(ALICE), 'r1'), reminder(ALICE, BOB)));
    await assertSucceeds(setDoc(reminderDoc(as(BOB), 'r2'), reminder(BOB, ALICE, { message: '' })));
  });

  test('a reminder must come from the caller, go to another member, and start unread', async () => {
    const db = as(ALICE);
    await assertFails(setDoc(reminderDoc(db, 'pretend'), reminder(BOB, ALICE)));
    await assertFails(setDoc(reminderDoc(db, 'self'), reminder(ALICE, ALICE)));
    await assertFails(setDoc(reminderDoc(db, 'outsider'), reminder(ALICE, CAROL)));
    await assertFails(setDoc(reminderDoc(db, 'alreadyRead'), reminder(ALICE, BOB, { read: true })));
  });

  test('someone outside the group cannot send reminders in it', async () => {
    await assertFails(setDoc(reminderDoc(as(CAROL), 'r1'), reminder(CAROL, BOB)));
  });

  test('the amount, message, group and fields are checked', async () => {
    const db = as(ALICE);
    await assertFails(setDoc(reminderDoc(db, 'zero'), reminder(ALICE, BOB, { amountCents: 0 })));
    await assertFails(setDoc(reminderDoc(db, 'negative'), reminder(ALICE, BOB, { amountCents: -5 })));
    await assertFails(setDoc(reminderDoc(db, 'fraction'), reminder(ALICE, BOB, { amountCents: 10.5 })));
    await assertFails(setDoc(reminderDoc(db, 'huge'), reminder(ALICE, BOB, { amountCents: 100000001 })));
    await assertFails(setDoc(reminderDoc(db, 'long'), reminder(ALICE, BOB, { message: 'x'.repeat(201) })));
    await assertFails(setDoc(reminderDoc(db, 'fakeName'), reminder(ALICE, BOB, { groupName: 'Fake group' })));
    await assertFails(setDoc(reminderDoc(db, 'noGroup'), reminder(ALICE, BOB, { groupId: 'missing' })));
    await assertFails(setDoc(reminderDoc(db, 'extra'), reminder(ALICE, BOB, { urgent: true })));
    await assertSucceeds(setDoc(reminderDoc(db, 'max'), reminder(ALICE, BOB, { message: 'x'.repeat(200) })));
  });

  test('only the sender and the recipient can read a reminder; inbox queries are allowed', async () => {
    await seed((db) => setDoc(doc(db, 'reminders', 'r1'), reminder(ALICE, BOB)));
    await assertSucceeds(getDoc(reminderDoc(as(BOB), 'r1')));
    await assertSucceeds(getDoc(reminderDoc(as(ALICE), 'r1')));
    await assertFails(getDoc(reminderDoc(as(CAROL), 'r1')));
    await assertFails(getDoc(reminderDoc(anonymous(), 'r1')));
    await assertSucceeds(getDocs(query(collection(as(BOB), 'reminders'), where('recipientId', '==', BOB))));
    await assertSucceeds(getDocs(query(collection(as(ALICE), 'reminders'), where('senderId', '==', ALICE))));
    await assertFails(getDocs(collection(as(BOB), 'reminders')));
    await assertFails(getDocs(query(collection(as(CAROL), 'reminders'), where('recipientId', '==', BOB))));
  });

  test('only the recipient can mark a reminder read or unread, and nothing else can change', async () => {
    await seed((db) => setDoc(doc(db, 'reminders', 'r1'), reminder(ALICE, BOB)));
    const bob = as(BOB);
    await assertSucceeds(updateDoc(reminderDoc(bob, 'r1'), { read: true }));
    await assertSucceeds(updateDoc(reminderDoc(bob, 'r1'), { read: false }));
    await assertFails(updateDoc(reminderDoc(bob, 'r1'), { amountCents: 1 }));
    await assertFails(updateDoc(reminderDoc(bob, 'r1'), { read: true, message: 'edited' }));
    await assertFails(updateDoc(reminderDoc(bob, 'r1'), { read: 'yes' }));
    await assertFails(updateDoc(reminderDoc(as(ALICE), 'r1'), { read: true }));
  });

  test('"Mark all as read" works as one batch for the recipient', async () => {
    await seed(async (db) => {
      await setDoc(doc(db, 'reminders', 'r1'), reminder(ALICE, BOB));
      await setDoc(doc(db, 'reminders', 'r2'), reminder(ALICE, BOB, { createdAt: 4 }));
    });
    const bob = as(BOB);
    const batch = writeBatch(bob);
    batch.update(reminderDoc(bob, 'r1'), { read: true });
    batch.update(reminderDoc(bob, 'r2'), { read: true });
    await assertSucceeds(batch.commit());
  });

  test('the sender or the recipient can delete a reminder; nobody else can', async () => {
    await seed(async (db) => {
      await setDoc(doc(db, 'reminders', 'r1'), reminder(ALICE, BOB));
      await setDoc(doc(db, 'reminders', 'r2'), reminder(ALICE, BOB));
    });
    await assertFails(deleteDoc(reminderDoc(as(CAROL), 'r1')));
    await assertSucceeds(deleteDoc(reminderDoc(as(BOB), 'r1')));
    await assertSucceeds(deleteDoc(reminderDoc(as(ALICE), 'r2')));
  });

  test('a reminder stays readable after its group is deleted', async () => {
    await seed((db) => setDoc(doc(db, 'reminders', 'r1'), reminder(ALICE, BOB)));
    await assertSucceeds(deleteDoc(doc(as(ALICE), 'groups', GROUP)));
    await assertSucceeds(getDoc(reminderDoc(as(BOB), 'r1')));
    await assertSucceeds(updateDoc(reminderDoc(as(BOB), 'r1'), { read: true }));
    await assertFails(setDoc(reminderDoc(as(ALICE), 'r2'), reminder(ALICE, BOB)));
  });
});

// ---- Project 2.5: receipt photos ----

// Shaped like FirestoreMapper.receiptToMap writes them.
const jpeg = (size) => Bytes.fromUint8Array(new Uint8Array(size).fill(7));
const receipt = (uploader, transactionId, extra = {}) => ({
  transactionId,
  uploaderId: uploader,
  createdAt: 4,
  width: 1200,
  height: 1600,
  image: jpeg(2048),
  ...extra,
});
const receiptDoc = (db, id) => doc(db, 'groups', GROUP, 'receipts', id);

describe('groups/{groupId}/receipts (Project 2.5: receipt photos)', () => {
  beforeEach(async () => {
    await seed(async (db) => {
      // Alice owns the group; Bob created the dinner expense and a settlement.
      await setDoc(doc(db, 'groups', GROUP), group(ALICE, [ALICE, BOB, CAROL]));
      await setDoc(txDoc(db, 'bobDinner'), expense(BOB, BOB, [share(ALICE, 500), share(BOB, 500)]));
      await setDoc(txDoc(db, 'bobPayback'), settlement(BOB, ALICE, 100));
    });
  });

  test("an expense's creator can attach receipt photos to it", async () => {
    await assertSucceeds(setDoc(receiptDoc(as(BOB), 'r1'), receipt(BOB, 'bobDinner')));
    await assertSucceeds(setDoc(receiptDoc(as(BOB), 'r2'), receipt(BOB, 'bobDinner', { createdAt: 5 })));
  });

  test('other members and outsiders cannot attach receipts to it', async () => {
    await assertFails(setDoc(receiptDoc(as(ALICE), 'r1'), receipt(ALICE, 'bobDinner')));
    await assertFails(setDoc(receiptDoc(as(BOB), 'r2'), receipt(ALICE, 'bobDinner')));
    await seed((db) => setDoc(doc(db, 'groups', GROUP), group(ALICE, [ALICE, BOB])));
    await assertFails(setDoc(receiptDoc(as(CAROL), 'r3'), receipt(CAROL, 'bobDinner')));
  });

  test('a receipt needs an existing expense, a bounded image and only the known fields', async () => {
    const bob = as(BOB);
    await assertFails(setDoc(receiptDoc(bob, 'noExpense'), receipt(BOB, 'missing')));
    await assertFails(setDoc(receiptDoc(bob, 'settlement'), receipt(BOB, 'bobPayback')));
    await assertFails(setDoc(receiptDoc(bob, 'empty'), receipt(BOB, 'bobDinner', { image: jpeg(0) })));
    await assertFails(setDoc(receiptDoc(bob, 'huge'), receipt(BOB, 'bobDinner', { image: jpeg(800001) })));
    await assertFails(setDoc(receiptDoc(bob, 'notBytes'), receipt(BOB, 'bobDinner', { image: 'abc' })));
    await assertFails(setDoc(receiptDoc(bob, 'noWidth'), receipt(BOB, 'bobDinner', { width: 0 })));
    await assertFails(setDoc(receiptDoc(bob, 'extra'), receipt(BOB, 'bobDinner', { caption: 'hi' })));
    await assertSucceeds(setDoc(receiptDoc(bob, 'max'), receipt(BOB, 'bobDinner', { image: jpeg(800000) })));
  });

  test('every member can view receipts and query them by expense; outsiders cannot', async () => {
    await seed((db) => setDoc(doc(db, 'groups', GROUP, 'receipts', 'r1'), receipt(BOB, 'bobDinner')));
    await assertSucceeds(getDoc(receiptDoc(as(CAROL), 'r1')));
    await assertSucceeds(getDocs(query(collection(as(ALICE), 'groups', GROUP, 'receipts'),
      where('transactionId', '==', 'bobDinner'))));
    await seed((db) => setDoc(doc(db, 'groups', GROUP), group(ALICE, [ALICE, BOB])));
    await assertFails(getDoc(receiptDoc(as(CAROL), 'r1')));
  });

  test('receipts cannot be edited; the uploader or the group owner can delete them', async () => {
    await seed(async (db) => {
      await setDoc(doc(db, 'groups', GROUP, 'receipts', 'r1'), receipt(BOB, 'bobDinner'));
      await setDoc(doc(db, 'groups', GROUP, 'receipts', 'r2'), receipt(BOB, 'bobDinner'));
    });
    await assertFails(updateDoc(receiptDoc(as(BOB), 'r1'), { width: 10 }));
    await assertFails(deleteDoc(receiptDoc(as(CAROL), 'r1')));
    await assertSucceeds(deleteDoc(receiptDoc(as(BOB), 'r1')));
    await assertSucceeds(deleteDoc(receiptDoc(as(ALICE), 'r2')));
  });

  test('deleting an expense deletes its receipts in the same batch', async () => {
    await seed((db) => setDoc(doc(db, 'groups', GROUP, 'receipts', 'r1'), receipt(BOB, 'bobDinner')));
    const bob = as(BOB);
    const batch = writeBatch(bob);
    batch.delete(receiptDoc(bob, 'r1'));
    batch.delete(txDoc(bob, 'bobDinner'));
    await assertSucceeds(batch.commit());
  });

  test('the owner can delete the group together with every receipt', async () => {
    await seed((db) => setDoc(doc(db, 'groups', GROUP, 'receipts', 'r1'), receipt(BOB, 'bobDinner')));
    const alice = as(ALICE);
    const batch = writeBatch(alice);
    batch.delete(receiptDoc(alice, 'r1'));
    batch.delete(txDoc(alice, 'bobDinner'));
    batch.delete(txDoc(alice, 'bobPayback'));
    batch.delete(doc(alice, 'groups', GROUP));
    await assertSucceeds(batch.commit());
  });
});
