set -e
S=shared/src/commonMain/kotlin/com/billsplitter/app; D=shots/src/main/kotlin/app; mkdir -p $D
for f in $S/core/ui/*.kt; do case $f in */AppTheme.kt|*/SplashScreen.kt|*/AppDatePicker.kt) ;; *) cp $f $D/;; esac; done
cp $S/core/base/BaseUiState.kt $S/core/i18n/I18n.kt $S/feature/settings/domain/model/AppSettings.kt $S/feature/bill/domain/model/BillModels.kt $S/feature/groups/domain/model/GroupModels.kt $D/
cp $S/feature/assign/presentation/{GroupItemSplit,ItemEditorSheet,AssignUiState,AssignIntent}.kt $S/feature/groups/presentation/{AddExpenseScreen,AddExpenseUiState,AddExpenseIntent}.kt $S/feature/groups/domain/usecase/SplitEquallyUseCase.kt $D/
cp $S/feature/bill/domain/usecase/UpdateItemUseCase.kt $S/feature/bill/domain/repository/BillRepository.kt $S/feature/bill/domain/usecase/CalculateSharesUseCase.kt $D/
python3 - <<'PY'
import re
p='shots/src/main/kotlin/app/AddExpenseScreen.kt';s=open(p).read()
a=s.index('@Composable\nfun AddExpenseScreen');b=s.index('@Composable\nprivate fun SectionLabel');s=s[:a]+s[b:]
s=s.replace('private fun AddExpenseContent','internal fun AddExpenseContent')
s=re.sub(r'import (org\.koin|androidx\.lifecycle|com\.billsplitter\.app\.core\.base).*\n','',s);open(p,'w').write(s)
PY
