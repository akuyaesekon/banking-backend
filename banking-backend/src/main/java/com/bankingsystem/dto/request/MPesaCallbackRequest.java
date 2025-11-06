package com.bankingsystem.dto.request;

import lombok.Data;

@Data
public class MPesaCallbackRequest {

    private String MerchantRequestID;
    private String CheckoutRequestID;
    private Integer ResultCode;
    private String ResultDesc;
    private CallbackMetadata CallbackMetadata;

    @Data
    public static class CallbackMetadata {
        private Item[] Item;

        @Data
        public static class Item {
            private String Name;
            private Object Value;
        }
    }
}