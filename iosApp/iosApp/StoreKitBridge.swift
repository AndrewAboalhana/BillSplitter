// StoreKitBridge — Split Pro on iOS with StoreKit 2 (Created by Andrew Abo Alhana — AA).
// Auto-renewable subscriptions in the "Split Pro" group: split_pro_monthly, split_pro_yearly (App Store Connect).
// The purchase carries appAccountToken = Supabase user id; Kotlin sends "apple:<transactionId>" to verify-purchase,
// and the server asks Apple for the real status. This file never decides who is Pro.
import Foundation
import StoreKit
import Shared

final class StoreKitBridge: NSObject, IosBillingHandler {
    static let productIds: [String: String] = ["monthly": "split_pro_monthly", "yearly": "split_pro_yearly"]
    private var updates: Task<Void, Never>?

    override init() {
        super.init()
        // Renewals / refunds that arrive while the app is open: finish them (the server learns from App Store notifications).
        updates = Task.detached {
            for await result in Transaction.updates {
                if case .verified(let t) = result { await t.finish() }
            }
        }
    }

    func loadProducts(callback: IosResultCallback) {
        Task {
            var out: [[String: Any]] = []
            if let products = try? await Product.products(for: Array(Self.productIds.values)) {
                for p in products {
                    guard let plan = Self.productIds.first(where: { $0.value == p.id })?.key else { continue }
                    var item: [String: Any] = [
                        "plan": plan,
                        "price": p.displayPrice,
                        "micros": NSDecimalNumber(decimal: p.price * 1_000_000).int64Value,
                        "currency": p.priceFormatStyle.currencyCode,
                    ]
                    if let sub = p.subscription, let offer = sub.introductoryOffer, offer.paymentMode == .freeTrial {
                        let eligible = await sub.isEligibleForIntroOffer
                        if eligible { item["trialDays"] = Self.days(offer.period) }
                    }
                    out.append(item)
                }
            }
            callback.onResult(status: "ok", value: Self.json(out))
        }
    }

    func purchase(planId: String, accountId: String, callback: IosResultCallback) {
        Task {
            guard let pid = Self.productIds[planId], let token = UUID(uuidString: accountId) else {
                callback.onResult(status: "error", value: "bad_request"); return
            }
            do {
                guard let product = try await Product.products(for: [pid]).first else {
                    callback.onResult(status: "error", value: "product_unavailable"); return
                }
                let result = try await product.purchase(options: [.appAccountToken(token)])
                switch result {
                case .success(let verification):
                    switch verification {
                    case .verified(let t):
                        await t.finish()
                        callback.onResult(status: "success", value: String(t.id))
                    case .unverified:
                        callback.onResult(status: "error", value: "unverified")
                    }
                case .pending:
                    callback.onResult(status: "pending", value: "")
                case .userCancelled:
                    callback.onResult(status: "cancelled", value: "")
                @unknown default:
                    callback.onResult(status: "error", value: "unknown")
                }
            } catch {
                // Short, safe reason for the UI/support (e.g. StoreKitError / SKError code), no personal data.
                let ns = error as NSError
                callback.onResult(status: "error", value: "purchase_failed_\(ns.domain.split(separator: ".").last ?? "x")_\(ns.code)")
            }
        }
    }

    func owned(callback: IosResultCallback) {
        Task {
            var ids: [String] = []
            for await result in Transaction.currentEntitlements {
                if case .verified(let t) = result, Self.productIds.values.contains(t.productID) { ids.append(String(t.id)) }
            }
            callback.onResult(status: "ok", value: Self.json(ids))
        }
    }

    private static func days(_ p: Product.SubscriptionPeriod) -> Int {
        switch p.unit {
        case .day: return p.value
        case .week: return p.value * 7
        case .month: return p.value * 30
        case .year: return p.value * 365
        @unknown default: return p.value
        }
    }

    private static func json(_ value: Any) -> String {
        guard let data = try? JSONSerialization.data(withJSONObject: value), let s = String(data: data, encoding: .utf8) else { return "[]" }
        return s
    }
}
