// Firestore ルールのテスト（iOS / Android クライアントの実際の読み書きを再現）
// 実行: npx firebase emulators:exec --only firestore "node firestore-tests/rules.test.mjs"
import { readFileSync } from 'node:fs';
import { initializeTestEnvironment, assertSucceeds, assertFails } from '@firebase/rules-unit-testing';
import {
  doc, setDoc, getDoc, updateDoc, deleteDoc, collection, query, where, getDocs,
  arrayUnion, arrayRemove, runTransaction, writeBatch, serverTimestamp, Timestamp
} from 'firebase/firestore';

const env = await initializeTestEnvironment({
  projectId: 'akiko-matching-test',
  firestore: { rules: readFileSync(new URL('../firestore.rules', import.meta.url), 'utf8'), host: '127.0.0.1', port: 8080 }
});

let passed = 0;
let failed = 0;
async function test(name, fn) {
  try {
    await fn();
    passed++;
    console.log(`  ✓ ${name}`);
  } catch (e) {
    failed++;
    console.log(`  ✗ ${name}\n    ${e.message}`);
  }
}

const alice = env.authenticatedContext('alice').firestore();
const bob = env.authenticatedContext('bob').firestore();
const carol = env.authenticatedContext('carol').firestore();
const anon = env.unauthenticatedContext().firestore();

const now = Timestamp.now();
const profile = (name) => ({ nickname: name, department: '情報科学部', bio: '', campus: '東広島キャンパス' });
const event = (host, extra = {}) => ({
  id: 'E1', hostId: host, hostName: host, hostDepartment: '情報科学部', campus: '東広島キャンパス',
  weekday: 2, period: 1, periods: [1], genres: ['勉強'], description: 'テスト', maxParticipants: 2,
  currentParticipants: 1, participantIDs: [host], isGuerrilla: false, createdAt: now, ...extra
});
const thread = (id, participants, extra = {}) => ({
  id, kind: 'eventGroup', eventId: 'E1', participantIDs: participants, partnerMemberId: 'alice',
  partnerName: 'alice', partnerDepartment: '情報科学部', subtitle: 's', messages: [], createdAt: now, ...extra
});
const message = (sender, id = 'M1') => ({ id, text: 'hi', senderId: sender, senderName: sender, sentAt: now, isDeleted: false });

console.log('users');
await test('本人はプロフィールを保存できる', () => assertSucceeds(setDoc(doc(alice, 'users/alice'), profile('alice'))));
await test('他人のプロフィールは書き換えられない', () => assertFails(setDoc(doc(bob, 'users/alice'), profile('bob'))));
await test('ログインユーザーは他人のプロフィールを読める', () => assertSucceeds(getDoc(doc(bob, 'users/alice'))));
await test('未ログインは読めない', () => assertFails(getDoc(doc(anon, 'users/alice'))));

console.log('events');
await test('自分を投稿者として募集を作成できる', () => assertSucceeds(setDoc(doc(alice, 'events/E1'), event('alice'))));
await test('他人になりすまして投稿できない', () => assertFails(setDoc(doc(bob, 'events/E2'), event('alice', { id: 'E2' }))));
await test('投稿者以外は編集できない', () => assertFails(setDoc(doc(bob, 'events/E1'), event('alice', { description: '改ざん' }))));
await test('投稿者は編集できる（setData 上書き）', () => assertSucceeds(setDoc(doc(alice, 'events/E1'), event('alice', { description: '編集' }))));
await test('参加（トランザクション）', () => assertSucceeds(runTransaction(bob, async (tx) => {
  const ref = doc(bob, 'events/E1');
  const snap = await tx.get(ref);
  const ids = [...snap.data().participantIDs, 'bob'];
  tx.update(ref, { currentParticipants: ids.length, participantIDs: ids });
})));
await test('満員の募集には参加できない', () => assertFails(updateDoc(doc(carol, 'events/E1'), {
  currentParticipants: 3, participantIDs: ['alice', 'bob', 'carol']
})));
await test('他人を勝手に参加させられない', () => assertFails(updateDoc(doc(carol, 'events/E1'), {
  currentParticipants: 2, participantIDs: ['alice', 'dave']
})));
await test('退出（自分だけ取り除く）', () => assertSucceeds(updateDoc(doc(bob, 'events/E1'), {
  currentParticipants: 1, participantIDs: ['alice']
})));
await test('他人を追い出せない', () => assertFails(updateDoc(doc(carol, 'events/E1'), {
  currentParticipants: 0, participantIDs: []
})));

console.log('chat_threads');
await test('募集チャットを作成（ホストと自分）', () => assertSucceeds(setDoc(doc(bob, 'chat_threads/T1'), thread('T1', ['alice', 'bob']))));
await test('自分を含まないチャットは作成できない', () => assertFails(setDoc(doc(carol, 'chat_threads/T2'), thread('T2', ['alice', 'bob']))));
await test('eventId で検索できる', () => assertSucceeds(getDocs(query(collection(carol, 'chat_threads'), where('eventId', '==', 'E1')))));
await test('kind == group で検索できる', () => assertSucceeds(getDocs(query(collection(carol, 'chat_threads'), where('kind', '==', 'group')))));
await test('参加中スレッドを購読できる', () => assertSucceeds(getDocs(query(collection(bob, 'chat_threads'), where('participantIDs', 'array-contains', 'bob')))));
await test('既存チャットへの参加（setData 上書き）', () => assertSucceeds(setDoc(doc(carol, 'chat_threads/T1'), thread('T1', ['alice', 'bob', 'carol']))));
await test('参加者はメッセージを送れる（arrayUnion）', () => assertSucceeds(updateDoc(doc(bob, 'chat_threads/T1'), { messages: arrayUnion(message('bob')) })));
await test('非参加者はメッセージを送れない', () => assertFails(updateDoc(doc(env.authenticatedContext('dave').firestore(), 'chat_threads/T1'), { messages: arrayUnion(message('dave', 'M2')) })));
await test('送信取り消し（messages 配列の書き換え）', () => assertSucceeds(updateDoc(doc(bob, 'chat_threads/T1'), { messages: [{ ...message('bob'), isDeleted: true }] })));
await test('参加中に件名などは変更できない', () => assertFails(updateDoc(doc(bob, 'chat_threads/T1'), { subtitle: '改ざん' })));
await test('退出（arrayRemove）', () => assertSucceeds(updateDoc(doc(carol, 'chat_threads/T1'), { participantIDs: arrayRemove('carol') })));
await test('他人をチャットから外せない', () => assertFails(updateDoc(doc(bob, 'chat_threads/T1'), { participantIDs: ['bob'] })));

console.log('募集削除');
await test('投稿者以外は募集を削除できない', () => assertFails(deleteDoc(doc(bob, 'events/E1'))));
await test('投稿者は募集を削除できる', () => assertSucceeds(deleteDoc(doc(alice, 'events/E1'))));
await test('投稿者は関連チャットを削除できる', () => assertSucceeds(deleteDoc(doc(alice, 'chat_threads/T1'))));

console.log('user_blocks');
await test('ブロックを保存', () => assertSucceeds(setDoc(doc(alice, 'user_blocks/alice_bob'), { blockerId: 'alice', blockedId: 'bob', timestamp: serverTimestamp() })));
await test('他人名義のブロックは作れない', () => assertFails(setDoc(doc(carol, 'user_blocks/alice_carol'), { blockerId: 'alice', blockedId: 'carol' })));
await test('自分をブロックしている人を検索できる', () => assertSucceeds(getDocs(query(collection(bob, 'user_blocks'), where('blockedId', '==', 'bob')))));
await test('無関係なブロック関係は読めない', () => assertFails(getDoc(doc(carol, 'user_blocks/alice_bob'))));
await test('ブロック解除', () => assertSucceeds(deleteDoc(doc(alice, 'user_blocks/alice_bob'))));

console.log('user_reports');
await test('通報を作成', () => assertSucceeds(setDoc(doc(alice, 'user_reports/R1'), {
  id: 'R1', reporterId: 'alice', reportedUserId: 'bob', reason: '迷惑行為', status: 'pending', createdAt: serverTimestamp()
})));
await test('通報は読めない', () => assertFails(getDoc(doc(alice, 'user_reports/R1'))));
await test('他人名義で通報できない', () => assertFails(setDoc(doc(alice, 'user_reports/R2'), {
  id: 'R2', reporterId: 'bob', reportedUserId: 'carol', reason: 'x', status: 'pending'
})));

console.log('デモデータ');
await test('デモデータを一括投入（旧IDの削除を含む）', () => {
  const batch = writeBatch(alice);
  batch.delete(doc(alice, 'events/11111111-1111-4111-8111-111111111111'));
  batch.set(doc(alice, 'events/D1'), { ...event('demo-akari-yamamoto', { id: 'D1', maxParticipants: 4 }), demoSeedId: 'akiko-current-db-demo' });
  batch.set(doc(alice, 'chat_threads/DT1'), { ...thread('DT1', ['demo-akari-yamamoto'], { kind: 'group' }), demoSeedId: 'akiko-current-db-demo' });
  batch.set(doc(alice, 'users/demo-akari-yamamoto'), { ...profile('山本あかり'), demoSeedId: 'akiko-current-db-demo' });
  return assertSucceeds(batch.commit());
});
await test('デモのオープンチャットに参加できる（デモ印は消える）', () =>
  assertSucceeds(setDoc(doc(bob, 'chat_threads/DT1'), thread('DT1', ['demo-akari-yamamoto', 'bob'], { kind: 'group' }))));
await test('デモ印の無い他人の募集はデモとして上書きできない', async () => {
  await env.withSecurityRulesDisabled((ctx) => setDoc(doc(ctx.firestore(), 'events/X1'), event('carol', { id: 'X1' })));
  return assertFails(setDoc(doc(alice, 'events/X1'), { ...event('demo-x', { id: 'X1' }), demoSeedId: 'akiko-current-db-demo' }));
});
await test('デモデータを一括削除', () => {
  const batch = writeBatch(alice);
  batch.delete(doc(alice, 'events/D1'));
  batch.delete(doc(alice, 'users/demo-akari-yamamoto'));
  return assertSucceeds(batch.commit());
});

await env.cleanup();
console.log(`\n${passed} passed, ${failed} failed`);
process.exit(failed === 0 ? 0 : 1);
