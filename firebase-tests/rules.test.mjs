// Run with:  cd firebase-tests && npm install && npm test   (needs Java 11+ for the emulators)
import { test, before, after, beforeEach, describe } from 'node:test';
import { readFileSync } from 'node:fs';
import { initializeTestEnvironment, assertSucceeds, assertFails } from '@firebase/rules-unit-testing';
import {
  doc, getDoc, setDoc, updateDoc, deleteDoc, addDoc, collection, query, where, orderBy, limit,
  getDocs, arrayUnion, serverTimestamp, runTransaction,
} from 'firebase/firestore';
import { ref, uploadBytes, getMetadata, deleteObject } from 'firebase/storage';

const BUYER = 'buyer1', SUP = 'sup1', SUP2 = 'sup2', OTHER = 'other1';
let env;

before(async () => {
  env = await initializeTestEnvironment({
    projectId: 'demo-cti-cart',
    firestore: { rules: readFileSync(new URL('../firestore.rules', import.meta.url), 'utf8'), host: '127.0.0.1', port: 8080 },
    storage: { rules: readFileSync(new URL('../storage.rules', import.meta.url), 'utf8'), host: '127.0.0.1', port: 9199 },
  });
});
after(async () => { await env.cleanup(); });

const db = (uid) => (uid ? env.authenticatedContext(uid).firestore() : env.unauthenticatedContext().firestore());
const st = (uid) => (uid ? env.authenticatedContext(uid).storage() : env.unauthenticatedContext().storage());

// Seed data (bypasses rules)
async function seed() {
  await env.clearFirestore();
  await env.withSecurityRulesDisabled(async (ctx) => {
    const f = ctx.firestore();
    await setDoc(doc(f, 'users/buyer1'), { role: 'buyer', fullName: 'Bea', phone: '1' });
    await setDoc(doc(f, 'rfqs/r1'), { id: 'r1', userId: BUYER, partName: 'Flange', interestedSuppliers: [], timestamp: 1 });
    await setDoc(doc(f, 'machines/m1'), { supplierId: SUP, name: 'VMC', createdAt: 1 });
    await setDoc(doc(f, 'quotes/q1'), { rfqId: 'r1', buyerId: BUYER, supplierId: SUP, status: 'Pending', totalAmount: 1000, createdAt: 1 });
    await setDoc(doc(f, 'quotes/q2'), { rfqId: 'r1', buyerId: BUYER, supplierId: SUP, status: 'Accepted', totalAmount: 2500, createdAt: 2 });
    await setDoc(doc(f, 'chats/r1_sup1'), { rfqId: 'r1', buyerId: BUYER, supplierId: SUP, createdAt: 1 });
    await setDoc(doc(f, 'chats/r1_sup1/messages/m1'), { senderId: SUP, message: 'hi', timestamp: new Date() });
    await setDoc(doc(f, 'orders/q2'), {
      quoteId: 'q2', rfqId: 'r1', buyerId: BUYER, supplierId: SUP, totalAmount: 2500,
      stage: 'Confirmed', stageHistory: [{ stage: 'Confirmed', timestamp: 1 }], createdAt: 1,
    });
    await setDoc(doc(f, 'users/sup1/certificates/c1'), { name: 'ISO', fileUrl: 'x' });
  });
}
beforeEach(seed);

describe('users', () => {
  test('owner creates profile (role empty) and picks / switches role', async () => {
    const d = db('newbie');
    await assertSucceeds(setDoc(doc(d, 'users/newbie'), { fullName: 'N', role: '', email: 'n@x.com' }));
    await assertSucceeds(setDoc(doc(d, 'users/newbie'), { role: 'supplier', email: 'n@x.com' }, { merge: true }));
    await assertSucceeds(setDoc(doc(d, 'users/newbie'), { role: 'buyer' }, { merge: true }));
  });
  test('invalid role / other user writes denied', async () => {
    await assertFails(setDoc(doc(db('newbie'), 'users/newbie'), { role: 'admin' }));
    await assertFails(setDoc(doc(db(OTHER), 'users/buyer1'), { role: 'supplier' }, { merge: true }));
    await assertFails(setDoc(doc(db(null), 'users/x'), { role: '' }));
  });
  test('owner reads own profile; others and anonymous cannot; no listing', async () => {
    await assertSucceeds(getDoc(doc(db(BUYER), 'users/buyer1')));
    await assertFails(getDoc(doc(db(OTHER), 'users/buyer1')));
    await assertFails(getDoc(doc(db(null), 'users/buyer1')));
    await assertFails(getDocs(collection(db(BUYER), 'users')));
  });
  test('certificates: owner writes, signed-in reads, others cannot write', async () => {
    await assertSucceeds(setDoc(doc(db(SUP), 'users/sup1/certificates/c2'), { name: 'AS9100' }));
    await assertSucceeds(updateDoc(doc(db(SUP), 'users/sup1/certificates/c1'), { name: 'ISO 9001' }));
    await assertSucceeds(deleteDoc(doc(db(SUP), 'users/sup1/certificates/c1')));
    await assertFails(setDoc(doc(db(OTHER), 'users/sup1/certificates/c3'), { name: 'fake' }));
    await assertFails(deleteDoc(doc(db(OTHER), 'users/sup1/certificates/c1')));
    await assertSucceeds(getDoc(doc(db(BUYER), 'users/sup1/certificates/c1')));
    await assertSucceeds(getDocs(collection(db(BUYER), 'users/sup1/certificates')));
    await assertFails(getDoc(doc(db(null), 'users/sup1/certificates/c1')));
  });
});

describe('machines', () => {
  test('signed-in read/list; anonymous denied', async () => {
    await assertSucceeds(getDoc(doc(db(BUYER), 'machines/m1')));
    await assertSucceeds(getDocs(query(collection(db(BUYER), 'machines'), orderBy('createdAt', 'desc'))));
    await assertSucceeds(getDocs(query(collection(db(SUP), 'machines'), where('supplierId', '==', SUP), orderBy('createdAt', 'desc'))));
    await assertFails(getDoc(doc(db(null), 'machines/m1')));
  });
  test('owner create/update/delete; others cannot', async () => {
    await assertSucceeds(addDoc(collection(db(SUP), 'machines'), { supplierId: SUP, name: 'HMC' }));
    await assertFails(addDoc(collection(db(SUP), 'machines'), { supplierId: SUP2, name: 'spoof' }));
    await assertSucceeds(updateDoc(doc(db(SUP), 'machines/m1'), { name: 'VMC 2' }));
    await assertFails(updateDoc(doc(db(SUP), 'machines/m1'), { supplierId: SUP2 }));
    await assertFails(updateDoc(doc(db(SUP2), 'machines/m1'), { name: 'hijack' }));
    await assertFails(deleteDoc(doc(db(SUP2), 'machines/m1')));
    await assertSucceeds(deleteDoc(doc(db(SUP), 'machines/m1')));
  });
});

describe('rfqs', () => {
  test('anyone signed in reads; buyer creates own only', async () => {
    await assertSucceeds(getDocs(query(collection(db(SUP), 'rfqs'), orderBy('timestamp', 'desc'))));
    await assertSucceeds(getDocs(query(collection(db(BUYER), 'rfqs'), where('userId', '==', BUYER), orderBy('timestamp', 'desc'))));
    await assertFails(getDocs(collection(db(null), 'rfqs')));
    await assertSucceeds(setDoc(doc(db(BUYER), 'rfqs/r2'), { userId: BUYER, partName: 'Gear', interestedSuppliers: [] }));
    await assertFails(setDoc(doc(db(BUYER), 'rfqs/r3'), { userId: OTHER, partName: 'Gear' }));
  });
  test('supplier can only add themselves to interestedSuppliers', async () => {
    await assertSucceeds(updateDoc(doc(db(SUP), 'rfqs/r1'), { interestedSuppliers: arrayUnion(SUP) }));
    await assertFails(updateDoc(doc(db(SUP2), 'rfqs/r1'), { interestedSuppliers: arrayUnion(SUP) })); // adds someone else
    await assertFails(updateDoc(doc(db(SUP2), 'rfqs/r1'), { interestedSuppliers: [SUP2, 'x', 'y'] }));
    await assertFails(updateDoc(doc(db(SUP), 'rfqs/r1'), { partName: 'changed' }));
    await assertFails(updateDoc(doc(db(SUP), 'rfqs/r1'), { interestedSuppliers: arrayUnion(SUP), status: 'Closed' }));
  });
  test('buyer updates / deletes own; others cannot delete', async () => {
    await assertSucceeds(updateDoc(doc(db(BUYER), 'rfqs/r1'), { status: 'Closed' }));
    await assertFails(updateDoc(doc(db(BUYER), 'rfqs/r1'), { userId: OTHER }));
    await assertFails(deleteDoc(doc(db(SUP), 'rfqs/r1')));
    await assertSucceeds(deleteDoc(doc(db(BUYER), 'rfqs/r1')));
  });
});

describe('quotes', () => {
  const newQuote = (over = {}) => ({ rfqId: 'r1', buyerId: BUYER, supplierId: SUP, status: 'Pending', totalAmount: 10, ...over });
  test('supplier creates own pending quote for the right buyer', async () => {
    await assertSucceeds(setDoc(doc(db(SUP), 'quotes/new1'), newQuote()));
    await assertFails(setDoc(doc(db(SUP), 'quotes/new2'), newQuote({ supplierId: SUP2 })));
    await assertFails(setDoc(doc(db(SUP), 'quotes/new3'), newQuote({ buyerId: OTHER })));
    await assertFails(setDoc(doc(db(SUP), 'quotes/new4'), newQuote({ status: 'Accepted' })));
    await assertFails(setDoc(doc(db(null), 'quotes/new5'), newQuote()));
  });
  test('reads and queries match the app', async () => {
    await assertSucceeds(getDocs(query(collection(db(SUP), 'quotes'), where('supplierId', '==', SUP))));
    await assertSucceeds(getDocs(query(collection(db(BUYER), 'quotes'), where('buyerId', '==', BUYER))));
    await assertSucceeds(getDocs(query(collection(db(BUYER), 'quotes'), where('rfqId', '==', 'r1'), where('buyerId', '==', BUYER))));
    await assertSucceeds(getDoc(doc(db(SUP), 'quotes/q1')));
    await assertFails(getDoc(doc(db(OTHER), 'quotes/q1')));
    await assertFails(getDocs(query(collection(db(OTHER), 'quotes'), where('rfqId', '==', 'r1'))));
    await assertFails(getDocs(collection(db(BUYER), 'quotes')));
  });
  test('buyer accepts / rejects / negotiates; nothing else', async () => {
    await assertSucceeds(updateDoc(doc(db(BUYER), 'quotes/q1'), { status: 'Negotiation', updatedAt: 5 }));
    await assertSucceeds(updateDoc(doc(db(BUYER), 'quotes/q1'), { status: 'Accepted', updatedAt: 6 }));
    await assertFails(updateDoc(doc(db(BUYER), 'quotes/q2'), { status: 'Rejected' })); // already accepted
    await assertFails(updateDoc(doc(db(BUYER), 'quotes/q1'), { status: 'Accepted', totalAmount: 1 }));
    await assertFails(updateDoc(doc(db(SUP), 'quotes/q1'), { status: 'Accepted' }));
    await assertFails(updateDoc(doc(db(OTHER), 'quotes/q1'), { status: 'Rejected' }));
    await assertFails(deleteDoc(doc(db(BUYER), 'quotes/q1')));
  });
});

describe('chats and messages', () => {
  test('supplier creates chat on Interested (set merge); wrong id / wrong buyer denied', async () => {
    const data = { rfqId: 'r1', buyerId: BUYER, supplierId: SUP2, participants: [BUYER, SUP2], partName: 'Flange', createdAt: 1 };
    await assertSucceeds(setDoc(doc(db(SUP2), 'chats/r1_sup2'), data, { merge: true }));
    await assertSucceeds(setDoc(doc(db(SUP2), 'chats/r1_sup2'), { supplierName: 'Acme' }, { merge: true }));
    await assertFails(setDoc(doc(db(SUP2), 'chats/wrong_id'), data, { merge: true }));
    await assertFails(setDoc(doc(db(OTHER), 'chats/r1_other1'), { ...data, supplierId: OTHER, participants: [BUYER, OTHER], buyerId: 'victim' }, { merge: true }));
    await assertFails(setDoc(doc(db(OTHER), 'chats/r1_sup2'), data, { merge: true })); // not a participant
  });
  test('buyer can create the chat for an order (ensureChat)', async () => {
    await assertSucceeds(setDoc(doc(db(BUYER), 'chats/r1_sup2'),
      { rfqId: 'r1', buyerId: BUYER, supplierId: SUP2, participants: [BUYER, SUP2], partName: 'F', buyerName: 'B', createdAt: 1 }, { merge: true }));
  });
  test('participants read; strangers and anonymous cannot; list queries', async () => {
    await assertSucceeds(getDoc(doc(db(BUYER), 'chats/r1_sup1')));
    await assertSucceeds(getDoc(doc(db(SUP), 'chats/r1_sup1')));
    await assertFails(getDoc(doc(db(OTHER), 'chats/r1_sup1')));
    await assertFails(getDoc(doc(db(null), 'chats/r1_sup1')));
    await assertSucceeds(getDoc(doc(db(BUYER), 'chats/does_not_exist')));
    await assertSucceeds(getDocs(query(collection(db(BUYER), 'chats'), where('buyerId', '==', BUYER))));
    await assertSucceeds(getDocs(query(collection(db(SUP), 'chats'), where('supplierId', '==', SUP))));
    await assertFails(getDocs(collection(db(BUYER), 'chats')));
    await assertFails(getDocs(query(collection(db(OTHER), 'chats'), where('buyerId', '==', BUYER))));
  });
  test('chat summary updates: lastMessage, lastRead.{me}, own name', async () => {
    const now = Date.now();
    await assertSucceeds(setDoc(doc(db(SUP), 'chats/r1_sup1'),
      { lastMessage: 'hello', lastMessageAt: now, lastSenderId: SUP, lastRead: { [SUP]: now }, participants: [BUYER, SUP], supplierName: 'Acme' }, { merge: true }));
    await assertSucceeds(setDoc(doc(db(BUYER), 'chats/r1_sup1'), { lastRead: { [BUYER]: now } }, { merge: true }));
    await assertSucceeds(setDoc(doc(db(BUYER), 'chats/r1_sup1'), { buyerName: 'Bea Corp' }, { merge: true }));
    await assertFails(setDoc(doc(db(BUYER), 'chats/r1_sup1'), { lastRead: { [SUP]: now + 1 } }, { merge: true }));
    await assertFails(setDoc(doc(db(BUYER), 'chats/r1_sup1'), { supplierName: 'Fake' }, { merge: true }));
    await assertFails(setDoc(doc(db(BUYER), 'chats/r1_sup1'), { lastMessage: 'x', lastMessageAt: now, lastSenderId: SUP }, { merge: true }));
    await assertFails(updateDoc(doc(db(SUP), 'chats/r1_sup1'), { buyerId: OTHER }));
    await assertFails(updateDoc(doc(db(OTHER), 'chats/r1_sup1'), { lastMessage: 'x', lastSenderId: OTHER }));
    await assertFails(deleteDoc(doc(db(SUP), 'chats/r1_sup1')));
  });
  test('messages: participants send as themselves with a server timestamp', async () => {
    const col = (u) => collection(db(u), 'chats/r1_sup1/messages');
    await assertSucceeds(addDoc(col(BUYER), { senderId: BUYER, message: 'hi', timestamp: serverTimestamp() }));
    await assertFails(addDoc(col(BUYER), { senderId: SUP, message: 'spoof', timestamp: serverTimestamp() }));
    await assertFails(addDoc(col(OTHER), { senderId: OTHER, message: 'x', timestamp: serverTimestamp() }));
    await assertFails(addDoc(col(BUYER), { senderId: BUYER, message: '', timestamp: serverTimestamp() }));
    await assertFails(addDoc(col(BUYER), { senderId: BUYER, message: 'old', timestamp: new Date(0) }));
    await assertSucceeds(getDocs(query(col(SUP), orderBy('timestamp'))));
    await assertSucceeds(getDocs(query(col(SUP), orderBy('timestamp', 'desc'), limit(1))));
    await assertFails(getDocs(col(OTHER)));
    await assertFails(updateDoc(doc(db(SUP), 'chats/r1_sup1/messages/m1'), { message: 'edited' }));
    await assertFails(deleteDoc(doc(db(SUP), 'chats/r1_sup1/messages/m1')));
  });
});

describe('orders', () => {
  const orderFor = (qid, over = {}) => ({
    quoteId: qid, rfqId: 'r1', buyerId: BUYER, supplierId: SUP, buyerName: 'B', supplierName: 'S', partName: 'Flange',
    quantity: 10, totalAmount: 2500, deliveryTime: '7 days', stage: 'Confirmed',
    stageHistory: [{ stage: 'Confirmed', timestamp: 1 }], createdAt: 1, ...over,
  });
  test('buyer creates the order for an accepted quote (idempotent transaction)', async () => {
    await env.withSecurityRulesDisabled(async (ctx) => { await deleteDoc(doc(ctx.firestore(), 'orders/q2')); });
    const d = db(BUYER);
    const run = () => runTransaction(d, async (tx) => {
      const ref = doc(d, 'orders/q2');
      const snap = await tx.get(ref);
      if (snap.exists()) return false;
      tx.set(ref, orderFor('q2'));
      return true;
    });
    await assertSucceeds(run());
    await assertSucceeds(run()); // second run just sees it exists
  });
  test('create denied: pending quote, wrong amount, supplier, stranger, wrong stage', async () => {
    await env.withSecurityRulesDisabled(async (ctx) => { await deleteDoc(doc(ctx.firestore(), 'orders/q2')); });
    await assertFails(setDoc(doc(db(BUYER), 'orders/q1'), orderFor('q1', { totalAmount: 1000 }))); // quote still Pending
    await assertFails(setDoc(doc(db(BUYER), 'orders/q2'), orderFor('q2', { totalAmount: 1 })));
    await assertFails(setDoc(doc(db(SUP), 'orders/q2'), orderFor('q2')));
    await assertFails(setDoc(doc(db(OTHER), 'orders/q2'), orderFor('q2', { buyerId: OTHER })));
    await assertFails(setDoc(doc(db(BUYER), 'orders/q2'), orderFor('q2', { stage: 'Delivered' })));
    await assertFails(setDoc(doc(db(BUYER), 'orders/q2'), orderFor('q2', { supplierId: SUP2 })));
  });
  test('parties read; others cannot; queries', async () => {
    await assertSucceeds(getDoc(doc(db(BUYER), 'orders/q2')));
    await assertSucceeds(getDoc(doc(db(SUP), 'orders/q2')));
    await assertFails(getDoc(doc(db(OTHER), 'orders/q2')));
    await assertSucceeds(getDoc(doc(db(BUYER), 'orders/nope')));
    await assertSucceeds(getDocs(query(collection(db(BUYER), 'orders'), where('buyerId', '==', BUYER))));
    await assertSucceeds(getDocs(query(collection(db(SUP), 'orders'), where('supplierId', '==', SUP))));
    await assertFails(getDocs(collection(db(BUYER), 'orders')));
    await assertFails(getDocs(query(collection(db(OTHER), 'orders'), where('buyerId', '==', BUYER))));
  });
  test('supplier advances one stage at a time and nothing else', async () => {
    const d = db(SUP);
    const adv = (stage, n, over = {}) => runTransaction(d, async (tx) => {
      const ref = doc(d, 'orders/q2');
      await tx.get(ref);
      tx.update(ref, {
        stage, updatedAt: 9,
        stageHistory: Array.from({ length: n }, (_, i) => ({ stage: `s${i}`, timestamp: i })), ...over,
      });
    });
    await assertSucceeds(adv('In production', 2));
    await assertFails(adv('Delivered', 3)); // skips Shipped
    await assertSucceeds(adv('Shipped', 3));
    await assertFails(adv('Shipped', 4)); // not a forward step
    await assertFails(adv('Delivered', 5)); // history grew by 2
    await assertFails(adv('Delivered', 4, { totalAmount: 1 }));
    await assertSucceeds(adv('Delivered', 4));
    await assertFails(adv('Delivered', 5)); // already delivered
  });
  test('buyer, stranger cannot advance; nobody deletes', async () => {
    const patch = { stage: 'In production', updatedAt: 1, stageHistory: [{ stage: 'Confirmed', timestamp: 1 }, { stage: 'In production', timestamp: 2 }] };
    await assertFails(updateDoc(doc(db(BUYER), 'orders/q2'), patch));
    await assertFails(updateDoc(doc(db(OTHER), 'orders/q2'), patch));
    await assertFails(deleteDoc(doc(db(SUP), 'orders/q2')));
    await assertFails(deleteDoc(doc(db(BUYER), 'orders/q2')));
  });
});

describe('unknown collections', () => {
  test('everything else is closed', async () => {
    await assertFails(setDoc(doc(db(BUYER), 'misc/x'), { a: 1 }));
    await assertFails(getDoc(doc(db(BUYER), 'misc/x')));
  });
});

describe('storage', () => {
  const bytes = (n) => new Uint8Array(n);
  const meta = (t) => ({ contentType: t });
  const put = (uid, path, size, type) => uploadBytes(ref(st(uid), path), bytes(size), meta(type));

  test('owner uploads images and PDFs under companies/{uid}', async () => {
    await assertSucceeds(put(SUP, 'companies/sup1/photo_1.jpg', 1000, 'image/jpeg'));
    await assertSucceeds(put(SUP, 'companies/sup1/certificates/c1_1.pdf', 1000, 'application/pdf'));
    await assertFails(put(SUP2, 'companies/sup1/photo_2.jpg', 1000, 'image/jpeg'));
    await assertFails(put(null, 'companies/sup1/photo_3.jpg', 1000, 'image/jpeg'));
  });
  test('content type and size limits', async () => {
    await assertFails(put(SUP, 'companies/sup1/evil.html', 100, 'text/html'));
    await assertFails(put(SUP, 'companies/sup1/evil.apk', 100, 'application/vnd.android.package-archive'));
    await assertFails(put(SUP, 'companies/sup1/huge.jpg', 16 * 1024 * 1024, 'image/jpeg'));
    await assertSucceeds(put(SUP, 'companies/sup1/ok.jpg', 14 * 1024 * 1024, 'image/jpeg'));
    await assertFails(put(SUP, 'companies/sup1/huge.pdf', 26 * 1024 * 1024, 'application/pdf'));
  });
  test('machine images and RFQ drawings are per-user; legacy paths read-only', async () => {
    await assertSucceeds(put(SUP, 'machines/sup1/a.jpg', 1000, 'image/jpeg'));
    await assertFails(put(SUP, 'machines/sup1/a.pdf', 1000, 'application/pdf')); // machine photos: images only
    await assertFails(put(SUP2, 'machines/sup1/b.jpg', 1000, 'image/jpeg'));
    await assertSucceeds(put(BUYER, 'rfq_files/buyer1/d1', 1000, 'image/png'));
    await assertSucceeds(put(BUYER, 'rfq_files/buyer1/d2', 1000, 'application/pdf'));
    await assertFails(put(OTHER, 'rfq_files/buyer1/d3', 1000, 'image/png'));
    await assertFails(put(SUP, 'machines/legacy.jpg', 1000, 'image/jpeg'));
    await assertFails(put(BUYER, 'rfq_files/legacy', 1000, 'image/png'));
    await assertFails(put(SUP, 'other/anything.jpg', 1000, 'image/jpeg'));
  });
  test('signed-in read; anonymous denied; owner deletes', async () => {
    await env.withSecurityRulesDisabled(async (ctx) => {
      await uploadBytes(ref(ctx.storage(), 'machines/sup1/seed.jpg'), bytes(10), meta('image/jpeg'));
      await uploadBytes(ref(ctx.storage(), 'machines/old.jpg'), bytes(10), meta('image/jpeg'));
    });
    await assertSucceeds(getMetadata(ref(st(BUYER), 'machines/sup1/seed.jpg')));
    await assertSucceeds(getMetadata(ref(st(BUYER), 'machines/old.jpg')));
    await assertFails(getMetadata(ref(st(null), 'machines/sup1/seed.jpg')));
    await assertFails(deleteObject(ref(st(SUP2), 'machines/sup1/seed.jpg')));
    await assertSucceeds(deleteObject(ref(st(SUP), 'machines/sup1/seed.jpg')));
  });
});
