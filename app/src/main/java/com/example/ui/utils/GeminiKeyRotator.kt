package com.example.ui.utils

import android.content.Context
import android.util.Log

object GeminiKeyRotator {
    private const val TAG = "GeminiKeyRotator"
    private const val PREFS_NAME = "gemini_rotator_prefs"
    private const val KEY_CURRENT_INDEX = "current_key_index"

    val apiKeys = listOf(
        "AIzaSyDhpfgm7LtYZyzPJigfY70QnY5ogU0lVjo",
        "AIzaSyBBrZqhb9kaeGZtljcgDRUtI0bvVPZbABA",
        "AIzaSyBOwg1LO9STikHZH1wDj79weD4UeW6eDjg",
        "AIzaSyBj83pMY0Ao52ltvYhfLIUVN8n_O_RZpmQ",
        "AIzaSyDqXcOzwmB5N4_2Gq1mZnL8vkAZ4uOJ0Gs",
        "AIzaSyAMLLVlt36GBkQ88xpSk5e--EnQWo056pE",
        "AIzaSyBIFRO-fyjzNXr_1aX4eqqB6RCAgr8ZSCw",
        "AIzaSyBYb9VaX-QHb1jZFGfqXsJZHTCkjEF-C-4",
        "AIzaSyCM-9OdvD29_yD0yvLTjAjPM3ZIUZYiLm0",
        "AIzaSyAvoebprxv0mSpErQP4vRxavKBEtmrtDv0",
        "AIzaSyBq7C4FZO50vz9GA8Cn07LdzJxfjgjIZ08",
        "AIzaSyD69oc5r_RiyLTtE2fRTrYFAa5lcQ7CJQI",
        "AIzaSyCavBJxde8PvXzFPP4NM5ADjhWpInRSoN4",
        "AIzaSyBeScFWeyXnntRmTBlQmqEfE8qTWWpJFMU",
        "AIzaSyAo5CxHuZ8TiqS2ypO1UmhveCoQzuLtK5E",
        "AIzaSyBuvzVr_8VIxFMx3-_IMBapfzLWEDVdhRQ",
        "AIzaSyBQJuDaJuBaoh8YQsuA1sfw7uLSr5lkXRY",
        "AIzaSyCjIzVWB2QCthOrhXRALFOmlcBj9ZSOy_k",
        "AIzaSyCcPRbfF-cM1slZ9qU4VAc7n46jGxYBxic",
        "AIzaSyBBGzkVVR64nsI8DDoN64U_KbAwznclfe4",
        "AIzaSyDpgG2bZRmz6N2jEvMW8w8HzL_I17NJpBA",
        "AIzaSyCJU7n14IOtQmOqkPg_L03wjNbSB1uU5os",
        "AIzaSyBv4StE5yMrstQjpqAx9qcnf7KJutiMaFE",
        "AIzaSyATwrz4_Onit4Bxsr_LLs8qNKMjRsBdVd8",
        "AIzaSyAOj1tKGjiGCaXGJaTBrS6HzJNawXKNXf8",
        "AIzaSyAozPPXFwoK9k-lC00cBt6va6Z27-KUMe4",
        "AIzaSyCtcAw7yzGXAoGJBWCTYenvV_0AFwiNSoI",
        "AIzaSyBIiafCxfye_Zaj6qKTwJCRhzMBUaXZXy4",
        "AIzaSyCZ0d5eOh9aG6ZoHCfS93u71F3Q_j_IhvQ",
        "AIzaSyDLuOGKSsHywa3EXcqzvrJ8xdr_3sC-UYU",
        "AIzaSyBFhBnMQMjr6sHaksByxvCL6SvGrRrEAIg",
        "AIzaSyCE8Xv7MUqtZatj7jyGT6jDt-NEKTlVnEM",
        "AIzaSyDrPBY6cndd7I4AtrMwbVvztDBOnQwBTl4",
        "AIzaSyCEyAVtIwB_4SntwGY2ZNfEkmgumIaUgEM",
        "AIzaSyB58dF9FXWsJPN18RlZvaKSYqmlUbqma9U",
        "AIzaSyAFsAAegAc5Cl0-NMGrom5dgcXKc84pNVA",
        "AIzaSyDhcVL2ONMEQaJUGnFMsAh5vnrMKBw2K7o",
        "AIzaSyCh2HJfszwiIu8Fixem4kni4vKnp7QAOsY",
        "AIzaSyAlwO284TbWF10vjuCX5qqhKHJZ7flRecc",
        "AIzaSyDfuch-RibQrdOOHubPhz5bE09dv8xVP-E",
        "AIzaSyCJHGWlV0_EYougSWP80GULHJh5G_1wJO8",
        "AIzaSyCD3iWKuNCuBgOcoMXhem2Mwl4VDZnkpWA",
        "AIzaSyD9l3Zc3CtiqyHHu-KH-uTCzGbgTWiYv3A",
        "AIzaSyBzr0TMA_PnLvgoHXS16RQTWTL_zXkTMQM",
        "AIzaSyBRgLPMYvwny2vRsKPbPScPjjWK6McgzVE",
        "AIzaSyCCsSpOKGYXFzKLOCIaiweavUKJVD4Dk-4",
        "AIzaSyDMvYFgKYyY1aMFlRfcWBVvn0QsezSWC9g",
        "AIzaSyDK3QnjvDYAbrdgcaKG3FFMqHkuApDOWow",
        "AIzaSyBWcpRSOpmndGFTDi-74-6TAPR_8rO7Kds",
        "AIzaSyB2lNs7sxtIjLRKWzjL-NpdiRpxGcwJxvE",
        "AIzaSyAYMdCQoFl9MGzXqxE33kK9N4cNs_6p4EA",
        "AIzaSyAsNb3SoLd90hTdOujmpByQ5zBMKKhmHQ4",
        "AIzaSyDUxPwkUs-bwk54JjQ_9ZgqETACTx3C4oA",
        "AIzaSyAYLaLU7yY8fHjPcaiYKBwowiz50rtPn3Q",
        "AIzaSyDcYNyhqpHLqrKoJXtyey4R_tIUDJzRShM",
        "AIzaSyBq5V5RMa8tOJkTIboHitm1d2AfUn_mN98",
        "AIzaSyDl6csNq1qoZSze1HO6jLewCU4WHnffq_A",
        "AIzaSyDGY2u5nzKcrGhPaePV72727D-6PL3eplY",
        "AIzaSyCyCq-fhpnnzFwAOf4_9ZFiHAYe9m3BIGI",
        "AIzaSyBH6M9dluRNOXdw1rdaoqYCJjfeJaUO5TA",
        "AIzaSyA6Zazu1WHniNVhGITbhWUK5SfZYbzqp8E",
        "AIzaSyCfeZK6csX3jYsmMhMcOvyjKvJJ_kr5Ges",
        "AIzaSyAgHVr1-WGRW8rfL3IfsVFc5p-fw38gqqc",
        "AIzaSyDxcza8TAUbGgW5i3ljzXbM1I0qDbixekE",
        "AIzaSyAOW8dAcHhGtNu2NV4NUc-B4h1TdTL9MFc",
        "AIzaSyAZEe9TEwiK5aw_l-aSi0Hs6yTXpDRX3Mw",
        "AIzaSyDYlTR-TN2ag2c3jv4e_4c4yGntrqVcGb0",
        "AIzaSyAD9Z9Ng7t09kQ6r-_X-37xR2mhrJTN3pY",
        "AIzaSyBz9pw2tKjHmlw1adQh8wWLPhRm0bkJkIU",
        "AIzaSyDJkflDmddOSHuU6VmSgNG0GgheA2ybvIA",
        "AIzaSyD-p8bErOsJYfaR0-h0-W0jF1RROsjnrho",
        "AIzaSyBRHvMswp34xthuYdygD_wPQAYoYHv5G04",
        "AIzaSyC9LYldfalem0f6c0mFN8BHC6ZkYG6RDB4",
        "AIzaSyDeMG5QcpRF_sIg-nKYAsXxmAXCJwTFlgs",
        "AIzaSyBQ1N_ck6cdIsMyx87-6bFq-vzi0adKs08",
        "AIzaSyDBfRv0StCZXOItWwoi9eG7v9HvgKutElI",
        "AIzaSyApIVbNSfvJb5KX6K0mYQvamR3cLb127L0",
        "AIzaSyBMs4KBCLRN_vKWZfZmrb95uSur8mumHX4",
        "AIzaSyBBGo-X-3E4GpQD_HWk0INr4hY9DY9aCnU",
        "AIzaSyBUO_lGK4dceJzrHWpvrfn0bESrdXsD65M",
        "AIzaSyCa6g4Znmg6xqRFmtnJjvnM8kq4Txk8yxY",
        "AIzaSyA-SqyNlyZ1EtT-R0ARoPqLHoyMRwro1gU",
        "AIzaSyCpEJpg3XvgpZSBp0pJWVHG2icOytKrD8s",
        "AIzaSyCgrWSBlB0DCaCpkaFa48FTktDmjEV6IDQ",
        "AIzaSyAwf0UgMiin9Bx9IiPdUP1XOCwdcHxT7CM",
        "AIzaSyC6DgwPSFPiLfFHDp43i50iH-FTbi16Ggg",
        "AIzaSyDAqLSwSPpYAWMWb5U4bHCeXQV3r7PuKLE",
        "AIzaSyCh7W-6s0vlhjdOkXp5KmF_5VvbqBKnoT8",
        "AIzaSyDaaQbRzrnvLhNpnHuf0kIvcJ6tDM03S7k",
        "AIzaSyDjXYFb3hQEEnGFgwMiymp7gI6JC2bqceE",
        "AIzaSyBS0qflRgu0p0RIO4vMq1nbVAQUy8Ny-OM",
        "AIzaSyDbR_SObLyXzWmLTm0Zpi0lNarE-qlvvcI",
        "AIzaSyCjY0Y4OTgKd19ghXLKptaQ8K4SwaXbj08",
        "AIzaSyB0lJryU_ADME_OFDU6rTaU0IqqyBQBOAI",
        "AIzaSyBrwloK9U1e9wxkfs-v-qOBK8JAJHmK5DE",
        "AIzaSyBvnH32XBjUdU9n5_dXBYpLZBXKIn1mSSk",
        "AIzaSyB9ljujMkrnRf9fP8tQyg0wF6OOCaoE65Y",
        "AIzaSyCMuGjofgsozmwLLx3UIDXM8WBb9TeDgKs",
        "AIzaSyAslQQDaXLjuBeW_o1H06-riGdqZ2IDuMI",
        "AIzaSyBfHOeXDcwrr81YdEvJ0l2dTGMKcR15GaM"
    )

    fun getActiveKey(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val index = prefs.getInt(KEY_CURRENT_INDEX, 0)
        if (index in apiKeys.indices) {
            return apiKeys[index]
        }
        // Fail-safe reset
        prefs.edit().putInt(KEY_CURRENT_INDEX, 0).apply()
        return apiKeys.first()
    }

    fun rotateKey(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val currentIndex = prefs.getInt(KEY_CURRENT_INDEX, 0)
        val nextIndex = (currentIndex + 1) % apiKeys.size
        prefs.edit().putInt(KEY_CURRENT_INDEX, nextIndex).apply()
        Log.w(TAG, "Gemini API key exhausted! Rotated to index $nextIndex: ${apiKeys[nextIndex].take(6)}...")
        return apiKeys[nextIndex]
    }

    fun getActiveKeyIndex(context: Context): Int {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getInt(KEY_CURRENT_INDEX, 0)
    }
}
