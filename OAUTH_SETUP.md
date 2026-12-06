# إعداد تسجيل الدخول بـ Google وMicrosoft (مجاني)

معرّفات العميل (Client IDs) **ليست أسرارًا**، وتُوضع في `app/src/main/res/values/oauth.xml`.

## Google (Gmail)
1. https://console.cloud.google.com ← مشروع جديد (يُفضَّل مشروع مستقل لـ MailSphere).
2. APIs & Services ← Library ← فعّل **Gmail API**.
3. Google Auth Platform ← Audience: النوع **External**، والحالة **Testing**، وأضف **Test users** (حتى 100 بريد).
4. Data Access ← Add scopes: `https://mail.google.com/` و`openid` و`email`.
5. Clients ← Create client ← **Android**: Package `com.mailsphere.app`، وSHA-1 لمفتاح التوقيع، وفعّل **Enable custom URI scheme**.
6. ضع Client ID في `google_client_id`.

## Microsoft (Outlook / Hotmail / Live)
1. https://entra.microsoft.com ← App registrations ← New registration (حسابات المؤسسات والحسابات الشخصية).
2. Authentication ← Add platform ← **Mobile and desktop applications** ← Custom redirect URI: `com.mailsphere.app://oauth2redirect`.
3. Authentication ← **Allow public client flows = Yes**.
4. API permissions ← Office 365 Exchange Online ← Delegated ← `IMAP.AccessAsUser.All` و`SMTP.Send`، مع Microsoft Graph: `openid` و`email` و`offline_access` و`profile`.
5. ضع Application (client) ID في `microsoft_client_id`.
