//
//  SecurityBridge.swift
//  Keychain storage for the session tokens + DeviceCheck token for scan-receipt.
//
//  Created by Andrew Abo Alhana — AA
//

import Foundation
import Security
import DeviceCheck
import Shared

final class KeychainBridge: NSObject, IosKeychainHandler {
    private let service = (Bundle.main.bundleIdentifier ?? "com.aa.split") + ".secure"

    private func base(_ key: String) -> [String: Any] {
        [kSecClass as String: kSecClassGenericPassword, kSecAttrService as String: service, kSecAttrAccount as String: key]
    }

    func read(key: String) -> String? {
        var q = base(key)
        q[kSecReturnData as String] = true
        q[kSecMatchLimit as String] = kSecMatchLimitOne
        var out: AnyObject?
        guard SecItemCopyMatching(q as CFDictionary, &out) == errSecSuccess, let data = out as? Data else { return nil }
        return String(data: data, encoding: .utf8)
    }

    func write(key: String, value: String) -> Bool {
        let data = Data(value.utf8)
        let attrs: [String: Any] = [kSecValueData as String: data,
                                    kSecAttrAccessible as String: kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly]
        let status = SecItemUpdate(base(key) as CFDictionary, attrs as CFDictionary)
        if status == errSecItemNotFound {
            var add = base(key); attrs.forEach { add[$0.key] = $0.value }
            return SecItemAdd(add as CFDictionary, nil) == errSecSuccess
        }
        return status == errSecSuccess
    }

    func delete(key: String) { SecItemDelete(base(key) as CFDictionary) }
}

final class DeviceCheckBridge: NSObject, IosDeviceCheckHandler {
    func generate(callback: IosDeviceCheckCallback) {
        guard DCDevice.current.isSupported else { callback.onToken(token: nil); return }
        DCDevice.current.generateToken { data, _ in
            DispatchQueue.main.async { callback.onToken(token: data?.base64EncodedString()) }
        }
    }
}
