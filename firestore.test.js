const { test, after, before, beforeEach } = require("node:test");
const assert = require("node:assert/strict");
const fs = require("node:fs");
const {
  assertFails,
  assertSucceeds,
  initializeTestEnvironment,
} = require("@firebase/rules-unit-testing");

const PROJECT_ID = "gen-lang-client-0319894610";
const RULES = fs.readFileSync("firestore.rules", "utf8");

let testEnv;

before(async () => {
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules: RULES,
      host: "127.0.0.1",
      port: 8085,
    },
  });
});

beforeEach(async () => {
  await testEnv.clearFirestore();
});

after(async () => {
  await testEnv.cleanup();
});

function userDb(uid, email = `${uid}@example.com`, verified = true) {
  return testEnv
    .authenticatedContext(uid, { email, email_verified: verified })
    .firestore();
}

function adminDb() {
  return testEnv
    .authenticatedContext("admin-uid", {
      email: "elmokhtar450@gmail.com",
      email_verified: true,
    })
    .firestore();
}

function anonDb() {
  return testEnv.unauthenticatedContext().firestore();
}

test("unauthenticated users cannot read or write any collection", async () => {
  const db = anonDb();
  await assertFails(db.doc("sohba_directory/u1").get());
  await assertFails(db.doc("app_config/welcome").get());
  await assertFails(db.doc("khatmah_meta/state").get());
  await assertFails(db.doc("users/u1").get());
});

test("users PII isolation: owner and admin can read/write, others denied", async () => {
  const u1 = userDb("u1");
  const u2 = userDb("u2");
  const adm = adminDb();

  await assertSucceeds(
    u1.doc("users/u1").set({
      userId: "u1",
      displayName: "أحمد",
      fullPhone: "01012345678",
      email: "u1@example.com",
      country: "مصر",
      governorate: "القاهرة",
      useGps: false,
      xp: 0,
      streakDays: 0,
      activeAccount: true,
      profileCompleted: true,
    })
  );

  await assertSucceeds(u1.doc("users/u1").get());
  await assertFails(u2.doc("users/u1").get());
  await assertFails(u2.collection("users").get());
  await assertSucceeds(adm.collection("users").get());
  await assertSucceeds(adm.doc("users/u1").get());

  // User cannot re-enable own deactivated account
  await assertSucceeds(u1.doc("users/u1").update({ displayName: "أحمد علي" }));
  await assertSucceeds(adm.doc("users/u1").update({ activeAccount: false }));
  await assertFails(u1.doc("users/u1").update({ activeAccount: true }));
});

test("sohba_directory enforces masked 4-digit phonePrefix4 only", async () => {
  const u1 = userDb("u1");
  const u2 = userDb("u2");

  // Full phone leaked into phonePrefix4 MUST FAIL
  await assertFails(
    u1.doc("sohba_directory/u1").set({
      userId: "u1",
      displayName: "أحمد",
      phonePrefix4: "01012345678",
      country: "مصر",
      governorate: "القاهرة",
      xp: 10,
      activeAccount: true,
    })
  );

  // Only first 4 digits SUCCEEDS and is readable by u2
  await assertSucceeds(
    u1.doc("sohba_directory/u1").set({
      userId: "u1",
      displayName: "أحمد",
      phonePrefix4: "0101",
      country: "مصر",
      governorate: "القاهرة",
      xp: 10,
      activeAccount: true,
      prayedFajr: true,
      prayedDhuhr: false,
      prayedAsr: false,
      prayedMaghrib: false,
      prayedIsha: false,
      lastPrayerDate: "2026-12-27",
      avatarIndex: 0,
    })
  );

  await assertSucceeds(u2.collection("sohba_directory").get());
  await assertFails(u2.doc("sohba_directory/u1").update({ xp: 999 }));
});

test("admin-only global collections: app_config, daily_tasks, daily_program_posts, announcements", async () => {
  const u1 = userDb("u1");
  const adm = adminDb();
  const fakeAdmin = userDb("fake", "elmokhtar450@gmail.com", false);

  await assertFails(
    u1.doc("app_config/welcome").set({
      configKey: "welcome",
      title: "ترحيب",
      value: "أهلاً",
      category: "texts",
    })
  );
  await assertFails(
    fakeAdmin.doc("app_config/welcome").set({
      configKey: "welcome",
      title: "ترحيب",
      value: "أهلاً",
      category: "texts",
    })
  );
  await assertSucceeds(
    adm.doc("app_config/welcome").set({
      configKey: "welcome",
      title: "ترحيب",
      value: "مرحباً بكم في الصحبة الصالحة",
      category: "texts",
      updatedBy: "admin-uid",
    })
  );
  await assertSucceeds(u1.doc("app_config/welcome").get());

  await assertFails(
    u1.doc("daily_tasks/t1").set({
      title: "صلاة الفجر",
      category: "صلاة",
      xpReward: 50,
      targetCount: 1,
      activeTask: true,
    })
  );
  await assertSucceeds(
    adm.doc("daily_tasks/t1").set({
      title: "صلاة الفجر",
      category: "صلاة",
      xpReward: 50,
      targetCount: 1,
      activeTask: true,
    })
  );
  await assertSucceeds(u1.collection("daily_tasks").get());

  await assertFails(
    u1.doc("announcements/a1").set({
      title: "تنبيه",
      body: "رسالة",
      activeAnnouncement: true,
    })
  );
  await assertSucceeds(
    adm.doc("announcements/a1").set({
      title: "تنبيه",
      body: "رسالة للجميع",
      priority: "high",
      activeAnnouncement: true,
    })
  );
  await assertSucceeds(u1.collection("announcements").get());
});

test("prayer_reminders cross-device flow and terminal prayed lock", async () => {
  const u1 = userDb("u1");
  const u2 = userDb("u2");
  const u3 = userDb("u3");

  // Cannot remind yourself
  await assertFails(
    u1.doc("prayer_reminders/self").set({
      senderUid: "u1",
      senderName: "أحمد",
      receiverUid: "u1",
      receiverName: "أحمد",
      prayerKey: "fajr",
      prayerLabel: "الفجر",
      message: "يلا قوم صلي",
      status: "pending",
      dateKey: "2026-12-27",
    })
  );

  // Valid reminder from u1 -> u2
  await assertSucceeds(
    u1.doc("prayer_reminders/rem1").set({
      senderUid: "u1",
      senderName: "أحمد",
      receiverUid: "u2",
      receiverName: "محمد",
      prayerKey: "fajr",
      prayerLabel: "الفجر",
      message: "يلا قوم صلي الفجر 🤍",
      status: "pending",
      dateKey: "2026-12-27",
    })
  );

  // u3 cannot read u1->u2 reminder
  await assertFails(u3.doc("prayer_reminders/rem1").get());
  // sender and receiver can read
  await assertSucceeds(u1.doc("prayer_reminders/rem1").get());
  await assertSucceeds(u2.doc("prayer_reminders/rem1").get());
  // Scoped list queries succeed
  await assertSucceeds(
    u2.collection("prayer_reminders").where("receiverUid", "==", "u2").get()
  );
  await assertSucceeds(
    u1.collection("prayer_reminders").where("senderUid", "==", "u1").get()
  );
  // Sender cannot fake "prayed"
  await assertFails(u1.doc("prayer_reminders/rem1").update({ status: "prayed" }));
  // Receiver marks "prayed"
  await assertSucceeds(u2.doc("prayer_reminders/rem1").update({ status: "prayed" }));
  // Once prayed, permanently locked
  await assertFails(u2.doc("prayer_reminders/rem1").update({ status: "pending" }));
});

test("owner-locked 30-Juz Khatmah and auto-new-round rollover", async () => {
  const u1 = userDb("u1");
  const u2 = userDb("u2");

  // u1 reserves juz 1 of round 1
  await assertSucceeds(
    u1.doc("khatmah_juz/r1_j1").set({
      roundNumber: 1,
      juzNumber: 1,
      status: "reserved",
      ownerUid: "u1",
      ownerName: "أحمد",
    })
  );

  // u2 CANNOT steal or overwrite or complete u1's reserved juz
  await assertFails(
    u2.doc("khatmah_juz/r1_j1").set({
      roundNumber: 1,
      juzNumber: 1,
      status: "reserved",
      ownerUid: "u2",
      ownerName: "محمد",
    })
  );
  await assertFails(u2.doc("khatmah_juz/r1_j1").update({ status: "completed" }));

  // u1 completes own reserved juz
  await assertSucceeds(u1.doc("khatmah_juz/r1_j1").update({ status: "completed" }));

  // Completed juz is PERMANENTLY locked — even owner cannot touch it!
  await assertFails(u1.doc("khatmah_juz/r1_j1").update({ status: "reserved" }));
  await assertFails(u2.doc("khatmah_juz/r1_j1").update({ status: "reserved" }));

  // Owner cannot spoof ownerName while completing another reserved juz
  await assertSucceeds(
    u1.doc("khatmah_juz/r1_j2").set({
      roundNumber: 1,
      juzNumber: 2,
      status: "reserved",
      ownerUid: "u1",
      ownerName: "أحمد",
    })
  );
  await assertFails(
    u1.doc("khatmah_juz/r1_j2").update({ status: "completed", ownerName: "مزور" })
  );
  await assertSucceeds(u1.doc("khatmah_juz/r1_j2").update({ status: "completed" }));

  // First round meta creation + monotonic sync + rollover when 29 -> new round 2
  await assertSucceeds(
    u1.doc("khatmah_meta/state").set({
      roundNumber: 1,
      completedCount: 1,
    })
  );
  await assertSucceeds(
    u2.doc("khatmah_meta/state").update({
      roundNumber: 1,
      completedCount: 2,
    })
  );
  // Decreasing completedCount MUST FAIL
  await assertFails(
    u2.doc("khatmah_meta/state").update({
      roundNumber: 1,
      completedCount: 1,
    })
  );
  // Premature rollover MUST FAIL
  await assertFails(
    u2.doc("khatmah_meta/state").update({
      roundNumber: 2,
      completedCount: 0,
    })
  );

  // Seed count=29 as admin, then normal user completing 30th rolls over to round 2
  const adm = adminDb();
  await assertSucceeds(
    adm.doc("khatmah_meta/state").set({
      roundNumber: 1,
      completedCount: 29,
    })
  );
  await assertSucceeds(
    u2.doc("khatmah_meta/state").update({
      roundNumber: 2,
      completedCount: 0,
    })
  );
  // And round 2 juz 1 is fresh & reservable while r1_j1 stays permanently locked!
  await assertSucceeds(
    u2.doc("khatmah_juz/r2_j1").set({
      roundNumber: 2,
      juzNumber: 1,
      status: "reserved",
      ownerUid: "u2",
      ownerName: "محمد",
    })
  );
});

test("wakeup_pings cross-device ping and live reply (awake/prayed/sleeping)", async () => {
  const u1 = userDb("u1");
  const u2 = userDb("u2");
  const u3 = userDb("u3");

  // Cannot ping yourself
  await assertFails(
    u1.doc("wakeup_pings/self").set({
      senderUid: "u1",
      senderName: "أحمد",
      receiverUid: "u1",
      receiverName: "أحمد",
      message: "أنت صاحي ولا لأ؟",
      status: "pending",
      dateKey: "2026-12-27",
    })
  );

  // Valid ping from u1 -> u2
  await assertSucceeds(
    u1.doc("wakeup_pings/p1").set({
      senderUid: "u1",
      senderName: "أحمد",
      receiverUid: "u2",
      receiverName: "محمد",
      message: "أنت صاحي ولا لأ عشان صلاة الفجر؟",
      status: "pending",
      dateKey: "2026-12-27",
    })
  );

  // Outsider u3 cannot read
  await assertFails(u3.doc("wakeup_pings/p1").get());
  // Sender and receiver can read and query their own pings
  await assertSucceeds(u1.doc("wakeup_pings/p1").get());
  await assertSucceeds(u2.doc("wakeup_pings/p1").get());
  await assertSucceeds(
    u2.collection("wakeup_pings").where("receiverUid", "==", "u2").get()
  );
  await assertSucceeds(
    u1.collection("wakeup_pings").where("senderUid", "==", "u1").get()
  );

  // Sender cannot spoof reply
  await assertFails(u1.doc("wakeup_pings/p1").update({ status: "awake" }));
  // Invalid status denied
  await assertFails(u2.doc("wakeup_pings/p1").update({ status: "pending" }));
  // Receiver can reply awake, sleeping, or prayed
  await assertSucceeds(u2.doc("wakeup_pings/p1").update({ status: "awake" }));
  await assertSucceeds(u2.doc("wakeup_pings/p1").update({ status: "prayed" }));
  await assertSucceeds(u2.doc("wakeup_pings/p1").update({ status: "sleeping" }));
});

