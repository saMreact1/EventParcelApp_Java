package com.samreact.eventparcel.service;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.samreact.eventparcel.dto.bank.BankInfo;
import com.samreact.eventparcel.dto.bank.ResolveAccountRequest;
import com.samreact.eventparcel.dto.bank.ResolveAccountResponse;
import com.samreact.eventparcel.exception.BadRequestException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Service
public class BankService {

    private static final String PAYSTACK_BASE = "https://api.paystack.co";
    private final WebClient webClient;
    private volatile List<BankInfo> cachedBanks;

    @Value("${app.paystack.secret-key:}")
    private String paystackSecretKey;

    public BankService() {
        this.webClient = WebClient.builder().baseUrl(PAYSTACK_BASE).build();
    }

    public List<BankInfo> listBanks() {
        if (cachedBanks != null) {
            return cachedBanks;
        }

        if (paystackSecretKey == null || paystackSecretKey.isBlank()) {
            log.warn("Paystack secret key not configured, using fallback bank list");
            cachedBanks = getFallbackBanks();
            return cachedBanks;
        }

        try {
            var response = webClient.get()
                    .uri("/bank?country=nigeria&perPage=100")
                    .header("Authorization", "Bearer " + paystackSecretKey)
                    .retrieve()
                    .bodyToMono(PaystackListResponse.class)
                    .block();

            if (response != null && response.data() != null) {
                cachedBanks = response.data().stream()
                        .filter(b -> Boolean.TRUE.equals(b.active()) && !Boolean.TRUE.equals(b.isDeleted()))
                        .map(b -> BankInfo.builder()
                                .name(b.name())
                                .code(b.code())
                                .longcode(b.longcode())
                                .gateway(b.gateway())
                                .payWithBank(b.payWithBank())
                                .active(b.active())
                                .country(b.country())
                                .currency(b.currency())
                                .type(b.type())
                                .build())
                        .toList();
                return cachedBanks;
            }
        } catch (Exception e) {
            log.error("Failed to fetch banks from Paystack, using fallback: {}", e.getMessage());
        }
        cachedBanks = getFallbackBanks();
        return cachedBanks;
    }

    public ResolveAccountResponse resolveAccount(ResolveAccountRequest request) {
        if (paystackSecretKey == null || paystackSecretKey.isBlank()) {
            throw new BadRequestException("Paystack is not configured. Please add your secret key in application.properties to enable account name resolution.");
        }

        try {
            var response = webClient.get()
                    .uri("/bank/resolve?account_number={account}&bank_code={bank}", request.getAccountNumber(), request.getBankCode())
                    .header("Authorization", "Bearer " + paystackSecretKey)
                    .retrieve()
                    .bodyToMono(PaystackResolveResponse.class)
                    .block();

            if (response != null && response.data() != null) {
                return ResolveAccountResponse.builder()
                        .accountNumber(response.data().accountNumber())
                        .accountName(response.data().accountName())
                        .bankCode(request.getBankCode())
                        .build();
            }

            throw new BadRequestException("Could not resolve account. Please check account number and bank.");
        } catch (BadRequestException e) {
            throw e;
        } catch (WebClientResponseException e) {
            log.error("Paystack API error: {} {}", e.getStatusCode(), e.getMessage());
            if (e.getStatusCode().value() == 429) {
                throw new BadRequestException("Too many requests. Please wait a moment and try again.");
            }
            throw new BadRequestException("Could not resolve account. Please check account number and bank.");
        } catch (Exception e) {
            log.error("Failed to resolve account: {}", e.getMessage());
            throw new BadRequestException("Could not resolve account. Please check account number and bank.");
        }
    }

    private List<BankInfo> getFallbackBanks() {
        return List.of(
            bank("Access Bank", "044"),
            bank("Citibank Nigeria", "023"),
            bank("Ecobank Nigeria", "050"),
            bank("Fidelity Bank", "070"),
            bank("First Bank of Nigeria", "011"),
            bank("First City Monument Bank", "214"),
            bank("Globus Bank", "00100"),
            bank("Guaranty Trust Bank", "058"),
            bank("Heritage Bank", "030"),
            bank("Keystone Bank", "082"),
            bank("Kuda Bank", "090267"),
            bank("Opay", "090267"),
            bank("Palmpay", "090177"),
            bank("Polaris Bank", "076"),
            bank("Providus Bank", "101"),
            bank("Stanbic IBTC Bank", "221"),
            bank("Standard Chartered Bank", "068"),
            bank("Sterling Bank", "232"),
            bank("SunTrust Bank", "100"),
            bank("Titan Trust Bank", "102"),
            bank("Union Bank", "032"),
            bank("United Bank for Africa", "033"),
            bank("Unity Bank", "215"),
            bank("VFD Microfinance Bank", "090110"),
            bank("Wema Bank", "035"),
            bank("Zenith Bank", "057")
        );
    }

    private BankInfo bank(String name, String code) {
        return BankInfo.builder()
                .name(name)
                .code(code)
                .active(true)
                .country("Nigeria")
                .currency("NGN")
                .build();
    }

    // Paystack API response wrappers

    public record PaystackListResponse(List<PaystackBank> data) {}

    public record PaystackBank(
            String name,
            String code,
            String longcode,
            String gateway,
            @JsonProperty("pay_with_bank") String payWithBank,
            Boolean active,
            @JsonProperty("is_deleted") Boolean isDeleted,
            String country,
            String currency,
            String type
    ) {}

    public record PaystackResolveResponse(PaystackAccountData data) {}

    public record PaystackAccountData(
            @JsonProperty("account_number") String accountNumber,
            @JsonProperty("account_name") String accountName
    ) {}
}
