from importlib import resources
from pathlib import Path
from eu.algites.lib.naming.convention.impl.standard.aic_abstract_standard_name_convention_catalog import AIcAbstractStandardNameConventionCatalog


class AIcStandardPostfixNameConventionCatalog(AIcAbstractStandardNameConventionCatalog):
    """Standard StandardPostfix naming catalog for one source technology."""

    def __init__(self, category: str):
        super().__init__()
        self._category = category

    def get_catalog_source_urls(self) -> list[str]:
        filename = f'standard-postfix-{self._category}-name-conventions.yml'
        for package, subpath in (
                ('algites.pub.lib.general.naming.convention.profile.standardpostfix', ('eu', 'algites', 'lib', 'naming', 'convention', 'sourcecode')),
                ('eu.algites.lib.naming.convention', ('sourcecode',))):
            try:
                resource = resources.files(package).joinpath(*subpath, filename)
            except (ModuleNotFoundError, TypeError):
                continue
            if resource.is_file():
                return [Path(str(resource)).resolve().as_uri()]
        raise FileNotFoundError(filename)
