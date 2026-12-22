# Sending SmartDine emails from Microsoft 365

SmartDine sends sign-up codes and password-reset codes from a Microsoft 365 mailbox through
**Microsoft Graph**. It signs in as an *app* (ID + secret), not with a mailbox password, because
Microsoft is switching off password-based SMTP for Microsoft 365 at the end of December 2026.

You need four values in `src/main/resources/application.yml` (section `app.mail`):

| Setting | Where it comes from |
|---|---|
| `from` | the mailbox that sends, e.g. `no-reply@rubsaltech.com` (step 1) |
| `tenant-id` | Directory (tenant) ID (step 2) |
| `client-id` | Application (client) ID (step 2) |
| `client-secret` | the secret **Value** (step 4) |

## 1. Create the sending mailbox (free)

1. Open **https://admin.microsoft.com** (Microsoft 365 admin center).
2. **Teams & groups → Shared mailboxes → Add a shared mailbox**.
3. Name: `SmartDine`, Email: `no-reply` @ `rubsaltech.com` → **Save changes**.

A shared mailbox needs no licence. (An existing user's mailbox also works.)
The domain `rubsaltech.com` must already be added under **Settings → Domains**.

## 2. Register the app

1. Open **https://entra.microsoft.com** → **Applications → App registrations → New registration**.
2. Name: `SmartDine Mailer`. Supported account types: **Accounts in this organizational directory only**.
   Redirect URI: leave empty. → **Register**.
3. On the app's **Overview** page copy:
   - **Application (client) ID** → `client-id`
   - **Directory (tenant) ID** → `tenant-id`

## 3. Allow it to send mail

1. In the app: **API permissions → Add a permission → Microsoft Graph → Application permissions**.
2. Search `Mail.Send`, tick it → **Add permissions**.
3. Click **Grant admin consent for <your organisation>** → **Yes**.
   The status column must show a green tick ("Granted").

(You can remove the default delegated `User.Read` permission; it is not used.)

## 4. Create the secret

1. In the app: **Certificates & secrets → Client secrets → New client secret**.
2. Description `SmartDine server`, Expires: **24 months** → **Add**.
3. Copy the **Value** column right away (it is shown only once). Not the "Secret ID".
   → `client-secret`

Put a reminder in your calendar: before it expires, create a new secret and update the server.

## 5. Put the values in the code

`src/main/resources/application.yml`:

```yaml
app:
  mail:
    from: ${MAIL_FROM:no-reply@rubsaltech.com}
    microsoft:
      tenant-id: ${MS_TENANT_ID:xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx}
      client-id: ${MS_CLIENT_ID:xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx}
      client-secret: ${MS_CLIENT_SECRET:the-secret-value}
```

Then build (`./mvnw -DskipTests package`) and upload `target/smartdine.war` to
`/var/lib/tomcat10/webapps/smartdine.war`.

The secret is now inside the code: keep the repository **private**.

## 6. Test

Open the admin panel → **Create a business account** with a real email address → you should get
"Your SmartDine verification code: …" within a few seconds (check spam the first time).

If it fails, the screen says "We could not send the email right now" and the server log has the reason:

```bash
journalctl -u tomcat10 | grep "via Microsoft 365" | tail -3
```

| Log says | Fix |
|---|---|
| `401 ... invalid_client` | wrong `client-secret` (use the Value, not the Secret ID) or it expired |
| `400 ... AADSTS90002` / tenant not found | wrong `tenant-id` |
| `400 ... AADSTS700016` | wrong `client-id` |
| `403 ... ErrorAccessDenied` | `Mail.Send` (Application) missing or admin consent not granted |
| `404 ... ErrorInvalidUser` / `MailboxNotEnabledForRESTAPI` | `from` mailbox does not exist in Microsoft 365 |

The code is also in that log line, so you can give it to a user by hand while you fix the setup.

## Optional: limit the app to this one mailbox

`Mail.Send` (Application) lets the app send as any mailbox in your organisation. Exchange Online can
limit it to `no-reply@rubsaltech.com` only (RBAC for Applications in Exchange Online PowerShell).
Recommended once everything works.
