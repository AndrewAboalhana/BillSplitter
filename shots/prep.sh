set -e
S=shared/src/commonMain/kotlin/com/billsplitter/app; D=shots/src/main/kotlin/app; mkdir -p $D
for f in $S/core/ui/*.kt; do case $f in */AppTheme.kt|*/SplashScreen.kt|*/AppDatePicker.kt) ;; *) cp $f $D/;; esac; done
cp $S/core/base/BaseUiState.kt $S/core/i18n/I18n.kt $S/feature/settings/domain/model/AppSettings.kt $S/feature/bill/domain/model/BillModels.kt $S/feature/groups/domain/model/GroupModels.kt $D/
cp $S/feature/settle/domain/model/SettleModels.kt $S/feature/settle/presentation/{SettleScreen,SettleUiState,SettleIntent}.kt $D/
python3 - <<'PY'
import re
p='shots/src/main/kotlin/app/SettleScreen.kt';s=open(p).read()
a=s.index('@Composable\nfun SettleScreen');b=s.index('/** "100" or');s=s[:a]+s[b:]
s=s.replace('navigationBarsPadding().','')
s=re.sub(r'import (org\.koin|androidx\.lifecycle|io\.ktor|androidx\.compose\.foundation\.layout\.navigationBarsPadding|com\.billsplitter\.app\.core\.(base|platform)).*\n','',s);open(p,'w').write(s)
PY
