#!/bin/bash

# SPDX-FileCopyrightText: The LineageOS Project
# SPDX-License-Identifier: Apache-2.0
#
# OxygenRR kopyası: LineageOS lineage-priv-template/make_key.sh ile aynı imza.
# $1 = anahtar adı, $2 = bit uzunluğu (varsayılan 2048, APEX için 4096)

set -u
# KEY_SUBJECT dışarıdan verilebilir; verilmezse LineageOS varsayılanı kullanılır.
subject="${KEY_SUBJECT:-/C=US/ST=California/L=Mountain View/O=Android/OU=Android/CN=Android/emailAddress=android@android.com}"
bash <(sed "s/2048/${2:-2048}/;/Enter password/,+1d" ../../../development/tools/make_key) \
 "$1" \
 "$subject"
