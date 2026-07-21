package cordova.plugin.stripeuiplugin;

import android.content.Intent;
import android.os.Bundle;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.stripe.android.PaymentConfiguration;
import com.stripe.android.paymentsheet.PaymentSheet;
import com.stripe.android.paymentsheet.PaymentSheetResult;

import java.util.HashMap;

public class CheckoutActivity extends AppCompatActivity {
    Intent resultIntent = new Intent();
    HashMap<String, String> resultMap = new HashMap<>();

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        resultMap.clear();
        Intent receivedIntent = getIntent();
        String publishableKey = receivedIntent.getStringExtra("publishableKey");
        String companyName = receivedIntent.getStringExtra("companyName");
        String paymentIntent = receivedIntent.getStringExtra("paymentIntent");
        String customerId = receivedIntent.getStringExtra("customerId");
        String ephemeralKey = receivedIntent.getStringExtra("ephemeralKey");
        String appleMerchantCountryCode = receivedIntent.getStringExtra("appleMerchantCountryCode");
        String billingEmail = receivedIntent.getStringExtra("billingEmail");
        String billingName = receivedIntent.getStringExtra("billingName");
        String billingPhone = receivedIntent.getStringExtra("billingPhone");
        String billingCity = receivedIntent.getStringExtra("billingCity");
        String billingCountry = receivedIntent.getStringExtra("billingCountry");
        String billingLine1 = receivedIntent.getStringExtra("billingLine1");
        String billingLine2 = receivedIntent.getStringExtra("billingLine2");
        String billingPostalCode = receivedIntent.getStringExtra("billingPostalCode");
        String billingState = receivedIntent.getStringExtra("billingState");
        boolean mobilePayEnabled = receivedIntent.getBooleanExtra("mobilePayEnabled", false);
        try {
            assert publishableKey != null;
            assert paymentIntent != null;
            assert companyName != null;
            assert customerId != null;
            assert ephemeralKey != null;
            assert appleMerchantCountryCode != null;
            PaymentConfiguration.init(this, publishableKey);
            PaymentSheet paymentSheet = new PaymentSheet(this, this::onPaymentSheetResult);
            PaymentSheet.Address billingAddress = new PaymentSheet.Address(billingCity, billingCountry, billingLine1, billingLine2, billingPostalCode, billingState);
            PaymentSheet.BillingDetails billingDetails = new PaymentSheet.BillingDetails(billingAddress, billingEmail, billingName, billingPhone);
            PaymentSheet.CustomerConfiguration customerConfig = new PaymentSheet.CustomerConfiguration(customerId, ephemeralKey);
            // Google Pay's own "Environment.Production" requires the app to
            // be registered/approved in the Google Pay Business Console -
            // using it with a Stripe test-mode key fails with
            // "This merchant is having trouble accepting your payment"
            // (OR_BIBED_11). Derive the environment from the publishable key
            // instead of hardcoding Production, so debug/sandbox builds work
            // without needing separate Google Pay registration.
            PaymentSheet.GooglePayConfiguration.Environment googlePayEnvironment = publishableKey.startsWith("pk_test_")
                    ? PaymentSheet.GooglePayConfiguration.Environment.Test
                    : PaymentSheet.GooglePayConfiguration.Environment.Production;
            PaymentSheet.GooglePayConfiguration googlePayConfig = mobilePayEnabled ? new PaymentSheet.GooglePayConfiguration(googlePayEnvironment, appleMerchantCountryCode) : null;
            // Use the Java-friendly Builder rather than the positional
            // constructor: PaymentSheet.Configuration is a Kotlin data class
            // and its constructor's parameter order/types shift across
            // Stripe SDK versions (this broke silently going from 20.26.0 to
            // 23.5.0 - the 4th positional arg became AddressDetails instead
            // of a nullable placeholder). The Builder is the stable surface
            // Stripe documents for Java consumers.
            PaymentSheet.Configuration configuration = new PaymentSheet.Configuration.Builder(companyName)
                    .customer(customerConfig)
                    .googlePay(googlePayConfig)
                    .defaultBillingDetails(billingDetails)
                    .build();
            paymentSheet.presentWithPaymentIntent(paymentIntent, configuration);
        } catch (Exception e) {
            resultMap.put("code", "2");
            resultMap.put("message", "PAYMENT_FAILED");
            resultMap.put("error", e.getMessage());
            resultIntent.putExtra("result", resultMap);
            setResult(RESULT_OK, resultIntent);
            finish();
        }
    }

    private void onPaymentSheetResult(final PaymentSheetResult paymentSheetResult) {
        resultMap.clear();
        if (paymentSheetResult instanceof PaymentSheetResult.Completed) {
            resultMap.put("code", "0");
            resultMap.put("message", "PAYMENT_COMPLETED");
        } else if (paymentSheetResult instanceof PaymentSheetResult.Canceled) {
            resultMap.put("code", "1");
            resultMap.put("message", "PAYMENT_CANCELED");
        } else if (paymentSheetResult instanceof PaymentSheetResult.Failed) {
            resultMap.put("code", "2");
            resultMap.put("message", "PAYMENT_FAILED");
            resultMap.put("error", ((PaymentSheetResult.Failed) paymentSheetResult).getError().getMessage());
        }
        resultIntent.putExtra("result", resultMap);
        setResult(RESULT_OK, resultIntent);
        finish();
    }
}
