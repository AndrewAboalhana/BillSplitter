set -e
S=shared/src/commonMain/kotlin/com/billsplitter/app; D=shots/src/main/kotlin/app; rm -rf $D; mkdir -p $D
cp $S/feature/recap/domain/model/*.kt $S/core/ui/RecapColors.kt $S/core/ui/Icons.kt $S/core/ui/AppColors.kt $S/core/base/BaseUiState.kt $D/
for f in RecapArt RecapCards RecapCopy RecapYearPages RecapProPages RecapMonthPages RecapUiState RecapIntent RecapHomeCard RecapScreen; do cp $S/feature/recap/presentation/$f.kt $D/; done
cp $S/core/i18n/I18n.kt $D/
python3 - <<'PY'
import re
p='shots/src/main/kotlin/app/RecapScreen.kt';s=open(p).read()
a=s.index('@Composable\nfun RecapScreen');b=s.index('private data class Ground');s=s[:a]+s[b:]
s=s.replace('private fun Story','internal fun Story')
s=re.sub(r'import (org\.koin|androidx\.lifecycle|com\.billsplitter\.app\.core\.(base\.Collect|platform)|kotlinx).*\n','',s);open(p,'w').write(s)
PY
