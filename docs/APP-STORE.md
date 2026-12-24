# App Store submission — Split (com.aa.split)

Everything to paste into App Store Connect. Never name Android or Google Play here (guideline 2.3.10).
Never commit the demo account's email or password: this repo is public. Type them in App Store Connect only.

## 1. Version page
### Arabic
**Name (30)**: `Split - قسّم الحساب`
**Subtitle (30)**: `قسّم الفاتورة على صحابك`
**Promotional text (170)**: `صوّر الفاتورة، وزّع الأصناف، واعرف كل واحد عليه كام بالخدمة والضريبة.`
**Keywords (100)**: `فاتورة,حساب,تقسيم,مصاريف,مطعم,صحاب,جروب,رحلة,سكن,ديون,خدمة,ضريبة,receipt,bill`

**Description**
```
Split بيخلّص حسبة الفاتورة في ثواني.
صوّر فاتورة المطعم أو الكافيه، والتطبيق يطلّع الأصناف والأسعار والخدمة والضريبة. بعدها وزّع كل صنف على اللي أكله، حتى لو الطبق مشترك، وكل واحد يعرف عليه كام بالظبط.

تقسيم الفاتورة
• صوّر الفاتورة أو اختارها من الصور أو اكتب الأصناف بإيدك
• راجع وعدّل أي صنف قبل التقسيم
• وزّع الصنف على أكتر من شخص
• شارك الفاتورة كصورة مع صحابك

الجروبات
• جروب للرحلة أو السكن أو الخروجات
• ادعي صحابك بكود أو لينك أو QR، أو ضيف أسماء من غير حساب
• رصيد واضح لكل واحد، وتسوية بأقل عدد تحويلات

Split Pro (اشتراك اختياري)
• جروبات بلا حدود (المجاني: جروب واحد تعمله، والانضمام مفتوح)
• ٣٠ مسحة فاتورة في اليوم بدل ٣
• أسماء صحابك محفوظة، وثيمات فواتير، وذكريات

الاشتراك شهري أو سنوي وبيتجدد لوحده لحد ما تلغيه، قبل ميعاد التجديد بـ ٢٤ ساعة على الأقل. الدفع من حساب Apple بتاعك، وتقدر تدير الاشتراك أو تلغيه من إعدادات حسابك على App Store.

الخصوصية
• المسح بيبدأ بس بعد موافقتك. صورة الفاتورة بتتبعت لخدمة ذكاء اصطناعي علشان تتقري، ومش بنحفظها.
• مش بنبيع بياناتك. وتقدر تمسح حسابك من جوه التطبيق.

شروط الاستخدام: https://www.apple.com/legal/internet-services/itunes/dev/stdeula/
سياسة الخصوصية: https://andrewaboalhana.github.io/BillSplitter/privacy-policy.html
```

### English
**Name**: `Split: Bill Splitter & Groups`
**Subtitle**: `Scan a receipt, split it fair`
**Promotional text**: `Photograph the receipt, assign the items, and see what everyone owes with service and tax.`
**Keywords**: `split,bill,receipt,scan,expenses,restaurant,friends,group,trip,roommates,share,owe,tip,tax`

**Description**
```
Split does the bill math in seconds.
Photograph a restaurant or café receipt and Split reads the items, prices, service and tax. Assign each item to whoever had it, shared dishes included, and everyone sees exactly what they owe.

Split a bill
• Take a photo, pick one from your library, or type the items yourself
• Check and edit any item before splitting
• Share one item between several people
• Send the result to your friends as an image

Groups
• One group for a trip, a flat or your regular outings
• Invite friends with a code, link or QR, or add people by name only
• Clear balances, and settling up with the fewest transfers

Split Pro (optional subscription)
• Unlimited groups (free: create one, join as many as you like)
• 30 receipt scans a day instead of 3
• Saved friend names, receipt themes and memories

The subscription is monthly or yearly and renews automatically until cancelled at least 24 hours before the end of the period. Payment is charged to your Apple Account, and you can manage or cancel it in your App Store account settings.

Privacy
• Scanning starts only after you agree. The receipt photo is sent to an AI service to be read, and we don't keep it.
• We don't sell your data. You can delete your account inside the app.

Terms of use: https://www.apple.com/legal/internet-services/itunes/dev/stdeula/
Privacy policy: https://andrewaboalhana.github.io/BillSplitter/privacy-policy.html
```

**Support URL**: https://andrewaboalhana.github.io/BillSplitter/support.html
**Privacy Policy URL**: https://andrewaboalhana.github.io/BillSplitter/privacy-policy.html
**Category**: Finance (secondary: Food & Drink). **Copyright**: `2026 Andrew Abo Alhana`

## 2. App Review Information
Sign-in required: **yes**; demo email account + password (typed in App Store Connect only). The account must be confirmed, free (not Pro),
and own one group with a few expenses. Attach a clear sample receipt photo. Notes:
```
Split divides restaurant bills and shared group expenses. It does not hold, move or process money: it only calculates who owes what.

HOW TO TEST
1. No account needed: open the app, continue as a guest, and enter items by hand or scan the attached sample receipt from the photo library.
2. Before the first scan a consent screen names the AI providers that receive the photo (Google Gemini; OpenAI or Anthropic if it is unavailable). Nothing is sent before "Agree". Consent can be withdrawn in Settings. Receipt photos are not stored.
3. Sign in with the demo account to see groups, balances and settling up.
4. The app opens in English, or in Arabic on phones set to Arabic or an Arab country. Change it in Account tab > Language.

SUBSCRIPTION
Split Pro (split_pro_monthly, split_pro_yearly): Account tab > Split Pro. It needs an account because what it unlocks (unlimited shared groups, saved friends, memories) is stored on the account. Restore purchases is at the top of that screen.

ACCOUNT DELETION
Account tab > Delete account (bottom of the page). For Sign in with Apple users we ask for Apple confirmation once more so the Apple tokens can be revoked.

USER CONTENT
People see each other's name and photo only through a group invitation or a profile link. Names go through a word filter, every profile has Report and Block, and we review reports in our admin dashboard. Contact: see the Support URL.

The free plan allows 3 receipt scans a day.
```

## 3. App Privacy answers
Tracking: **No**. Every type below: linked to the user = yes, purpose = App Functionality only. Same list as `iosApp/iosApp/PrivacyInfo.xcprivacy`.
| Data type | Why |
|---|---|
| Name, Email Address | account |
| User ID, Device ID | account; push token and scan limit per device |
| Photos or Videos | receipt photo sent for reading (not kept), profile photo |
| Purchase History | subscription status |
| Other Financial Info | bill amounts and group expenses |
| Other User Content | item, group and people names, notes |
| Product Interaction | number of scans, in-app activity |

## 4. Age rating
All violence / sexual / drugs / gambling questions: none. **User-generated content: yes** (names, photos, group names). Messaging or chat: no.
Unrestricted web access: no. Advertising: **yes** (shops may pay for a place in "Split deals"; no ad network). Answer the social questions as what the app is: no feed, no public discovery; people meet by invitation or link.

## 5. Subscriptions
Both products: price, Arabic + English name and description, review screenshot (paywall image), status **Ready to Submit**, and **added to the version** under "In-App Purchases and Subscriptions" (the first ones must be submitted together with a version).
Agreements, Tax and Banking: **Paid Apps agreement = Active**, or products don't load for the reviewer (2.1 rejection).

## 6. Before pressing Submit
- All migrations run on production, all Edge Functions deployed, secrets set (below).
- Privacy page opens and shows today's text (it is served from master).
- Trader status (EU Digital Services Act) filled in.
- On a TestFlight build of this version: guest scan, email sign-in, Google, Apple, buy, restore, delete an Apple account, push, both languages, airplane mode.

## Sign in with Apple token revocation (5.1.1(v))
developer.apple.com > Keys > new key with **Sign in with Apple** (primary App ID com.aa.split). Supabase secrets: `APPLE_SIWA_KEY_ID`, `APPLE_SIWA_KEY_P8` (whole file text);
`APPLE_TEAM_ID` and `APPLE_BUNDLE_ID` already exist for other functions. Then deploy `delete-account`. Without the key, deletion still works but nothing is revoked (logged as `apple revoke: not configured`).
