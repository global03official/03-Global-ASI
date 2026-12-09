# 03 Global ASI — Paytm Business Automatic Verification Server

This lightweight Node.js backend handles **100% automatic VIP activation** using your Paytm Business Merchant ID (`sIuiDe59923479807212`) and secret Merchant Key while keeping `firestore.rules` locked so hackers cannot spoof `APPROVED`.

## Deploy to Google Cloud Run (Recommended)

1. Put your secret `PAYTM_MERCHANT_KEY` from **Paytm Developer Dashboard -> API Keys** into Cloud Run environment variables (never commit it to Git or Android APK).
2. Deploy from this folder:
   ```bash
   gcloud run deploy asi03-paytm-gateway \
     --source . \
     --region asia-south1 \
     --allow-unauthenticated \
     --set-env-vars PAYTM_MID=sIuiDe59923479807212,PAYTM_WEBSITE=DEFAULT,PAYTM_ENV=PROD,FIRESTORE_DATABASE_ID=ai-studio-android-clonesyn-c05381d3-d08b-4342-965d-590fef5cf47b \
     --set-secrets PAYTM_MERCHANT_KEY=PAYTM_MERCHANT_KEY:latest
   ```
3. Copy the HTTPS URL output (e.g. `https://asi03-paytm-gateway-xxxx.a.run.app`), open **03 Global ASI -> Founder Payout Hub -> CEO Bank UPI & Approvals**, paste it into **Paytm Verification Server URL**, and tap **Save Owner Bank UPI Globally**.
