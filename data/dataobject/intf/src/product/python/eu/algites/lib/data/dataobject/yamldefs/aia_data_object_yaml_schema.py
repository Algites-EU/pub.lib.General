"""YAML source schema identity and instance-document metadata."""
from dataclasses import dataclass


@dataclass(frozen=True, slots=True)
class AIaDataObjectYamlSchema:
    """Format-local schema identity; independent of per-class naming conventions."""
    schema_id: str = ''
    schema_version: int = -1
    schema_url: str = ''
    data_source_schema_url_field: str = ''
    data_source_schema_identifier_field: str = ''
    data_source_schema_version_field: str = ''

    def __call__(self, target):
        """Attach this declaration to the decorated contract."""
        setattr(target, "__yaml_schema__", self)
        return target
