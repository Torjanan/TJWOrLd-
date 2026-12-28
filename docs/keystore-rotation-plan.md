# Keystore rotation plan (tayyar hai — rotation Abdul ke phone-test ke BAAD)

> Halat: PLAN + RELEASE CI TAYYAR, ROTATION ABHI NAHI.
> 2026-12-29 Abdul ne kaha: purani app delete karke nayi install hogi,
> keystore rotation aur rules deploy tayyar karo. Release APK ka manual
> workflow `.github/workflows/release.yml` tayyar hai (sirf haath se
> chalega, secret na hon to pehle step par fail). Asal rotation tab
> shuru hogi jab nayi chabi secret store mein set ho aur Firebase mein
> nayi SHA add ho jaye — us se pehle purani app delete NAHI karni.
> Is file mein koi secret nahi hai aur kabhi nahi hoga: na password,
> na keystore file, na private key. Sirf steps hain.

## Kyun rotation chahiye

Purani ZIPs Git history mein hain, is liye purani signing chabi ko
mehfooz nahi samajhna. Nayi chabi se bana APK hi aage ka asal APK hoga.

Do chabiyan alag hain, confuse nahi hona:

- **Debug chabi** (`debug.keystore`): sirf test APK ke liye, CI cache
  mein rehti hai, repo mein commit nahi hoti.
- **Release/upload chabi** (alias `upload`): asal release APK ke liye.
  Build usay `KEYSTORE_PATH` / `STORE_PASSWORD` / `KEY_PASSWORD`
  environment se parhta hai — ye values repo/chat mein kabhi nahi.

## Gate (shuru karne se pehle, sab lazmi)

- [ ] Abdul ka phone-test maujooda APK par pass (login lazmi).
- [ ] Us waqt ka code GitHub par commit/push aur CI green.
- [ ] Abdul ko pehle bata diya gaya: nayi chabi wala APK purani app par
      update NAHI hoga — purani uninstall, phir nayi install, phir
      dobara login. Data server par hai, phone se kuch nahi urega
      siwaye local login/cache ke.

## Steps (Muse karega, Abdul par sirf woh tap jo sirf woh kar sakta hai)

1. **Purani pehchan note karo (public hai, secret nahi):** purani
   chabi ke SHA-1 / SHA-256 fingerprints likh lo taake baad mein
   Firebase se purani entry pehchan kar hatayi ja sake.
2. **Nayi keystore banao:** mazboot password, alias `upload`, lambi
   validity (25 saal+). Password/keystore sirf secret store mein
   (CI secret / secure vault) — chat, GitHub repo, screenshot, is
   file mein KABHI nahi. Ek encrypted backup Abdul ke paas bhi ho:
   chabi kho gayi to usi pehchan se update kabhi nahi banega.
3. **Firebase mein nayi pehchan add karo:** app `com.torjanan.tjchatt`
   par nayi SHA-1 + SHA-256 add karo. Is marhalay par purani bhi
   rehne do (dono chalengi), warna Google login / App Check toot
   sakta hai.
4. **Nayi chabi se APK banao aur pehchan verify karo:** APK signer
   fingerprint nayi SHA-256 se match kare, tab hi aage barho.
   Match na ho to ruk jao, Abdul ko woh APK mat do.
5. **Phone par fresh install test:** purani app uninstall → nayi
   install → login (Google + email) → ek photo/post, ek chat, push
   notification check. Ye pass ho tab rotation kamyab hai.
6. **Purani pehchan hatao:** test pass ke BAAD Firebase se purani
   SHA-1/SHA-256 remove karo, purani keystore retire karo. Debug
   chabi alag hai — usay badalna ho to CI cache key bhi nayi karni
   hogi, ye alag faisla hai, release rotation ke saath lazmi nahi.
7. **Record karo:** rotation ki tareekh, nayi SHA fingerprints
   (public), aur ye ke purani hata di gayi — bina kisi secret ke.

## Rollback (kuch ulta ho jaye to)

- Step 5 se pehle: kuch nahi bigra, purana APK waisa hi chalta rahega.
- Nayi app install ke baad login/feature fail ho: nayi uninstall,
  purana APK dobara install, dobara login. Isi liye purani SHA
  step 6 se pehle nahi hatani.
- Purani SHA hatane ke baad wapas jana mushkil hai — ye step sirf
  phone-test pass ke baad, jaldi mein kabhi nahi.

## Play Store (kabhi jao to)

Wahi nayi chabi upload key hogi. Play par pehli upload se pehle
rotation mukammal ho, baad mein chabi badalna Play ke process se
hota hai aur asaan nahi.

## Sakht rules

- Password/keystore chat, GitHub, screenshot ya is file mein kabhi nahi.
- Abdul ke phone-test se pehle rotation bilkul nahi.
- Fingerprint (SHA-1/SHA-256) public pehchan hai, woh share ho sakti
  hai; chabi aur password kabhi nahi.


## Rules deploy order (queue locks batch ke saath)

Naye rules purani app ke create (message/post/notification/LIVE/group)
ko rok denge, is liye order ye hai, ulta nahi:

1. Naya APK (CI green wala) Abdul install kare — purani app delete
   karke fresh install, dobara login.
2. Install ke FORAN baad rules+indexes deploy:
   `firebase deploy --only firestore:rules,firestore:indexes --project gen-lang-client-0220970957`
   (plain `firebase deploy` kabhi nahi — Blaze/card trap).
3. Beech ke gap mein post/comment/message/gift test nahi karna;
   login aur feed parhna dono taraf chalega.
4. Deploy ke baad Studio sync verify, phir phone-test list.
