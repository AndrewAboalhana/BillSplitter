set -e
S=shared/src/commonMain/kotlin/com/billsplitter/app; D=shots/src/main/kotlin/app; H=$S/feature/household; mkdir -p $D
for f in $S/core/ui/*.kt; do case $f in */AppTheme.kt|*/SplashScreen.kt|*/AppDatePicker.kt) ;; *) cp $f $D/;; esac; done
cp $S/core/base/BaseUiState.kt $S/core/i18n/I18n.kt $S/feature/settings/domain/model/AppSettings.kt $S/feature/bill/domain/model/BillModels.kt $S/feature/update/domain/model/UpdateRequirement.kt $S/core/config/Rollout.kt $D/ 
cp $H/domain/model/*.kt $H/domain/usecase/{Parse,Search,Usual}*.kt $H/domain/HomeSession.kt $H/data/HomeCatalogParser.kt $D/
cp $H/presentation/{HomeKit,HomeIntro,HomeCards,HomeTabs}.kt $H/presentation/shopping/{ShoppingUiState,ShoppingIntent,ShoppingScreen,ShoppingSheets}.kt $H/presentation/settings/{HomeSettingsUiState,HomeSettingsIntent,HomeSettingsScreen}.kt $H/presentation/bills/{HomeBillsUiState,HomeBillsIntent,HomeBillsScreen,HomeBillsSheets}.kt $D/
python3 - <<'PY'
import re
D='shots/src/main/kotlin/app/'
def cut(f,a,b):
    s=open(D+f).read(); i=s.index(a); j=s.index(b,i); s=s[:i]+s[j:]
    s=re.sub(r'import (org\.koin|androidx\.lifecycle|io\.github|kotlinx\.coroutines|com\.billsplitter\.app\.core\.(base|platform)).*\n','',s)
    s=re.sub(r'import .*(HomeTabsViewModel|HomeTabsIntent)\n','',s); open(D+f,'w').write(s)
cut('ShoppingScreen.kt','@Composable\nfun ShoppingScreen','@Composable\ninternal fun ShoppingContent')
cut('HomeBillsScreen.kt','@Composable\nfun HomeBillsScreen','@Composable\ninternal fun HomeBillsContent')
cut('HomeSettingsScreen.kt','@Composable\nfun HomeSettingsScreen','@Composable\ninternal fun HomeSettingsContent')
cut('HomeTabs.kt','@Composable\nfun HomeTabsHost','@Composable\ninternal fun HomeTabs(')
s=open(D+'HomeCatalogParser.kt').read().replace('internal fun parseHomeCatalog','fun parseHomeCatalog'); open(D+'HomeCatalogParser.kt','w').write(s)
for f in ('ShoppingUiState.kt','HomeBillsUiState.kt'):
    s=open(D+f).read(); open(D+f,'w').write(s.replace('import com.billsplitter.app.core.base.BaseUiState\n','import com.billsplitter.app.core.base.BaseUiState\n'))
s=open(D+'HomeKit.kt').read().replace('import org.jetbrains.compose.resources.decodeToImageBitmap\n','import androidx.compose.ui.graphics.toComposeImageBitmap\n').replace('it.decodeToImageBitmap()','org.jetbrains.skia.Image.makeFromEncoded(it).toComposeImageBitmap()'); open(D+'HomeKit.kt','w').write(s)
PY
