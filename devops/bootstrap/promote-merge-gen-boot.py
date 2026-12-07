#!/usr/bin/env python3
"""Validate or refresh the common/util compiler enum seed."""
import argparse
from pathlib import Path
import shutil
import tempfile
import os

PRODUCT = Path(__file__).resolve().parents[2] / 'common/util/src/product'
PACKAGE = Path('eu/algites/lib/common/object/merging')
FILES = {'java': ('AIngValueMergeStrategy_1.java', 'AIngListMergeStrategy_1.java'),
         'python': ('aing_value_merge_strategy_1.py', 'aing_list_merge_strategy_1.py')}

def main():
    parser = argparse.ArgumentParser(description=__doc__)
    mode = parser.add_mutually_exclusive_group(required=True)
    mode.add_argument('--check', action='store_true')
    mode.add_argument('--refresh', action='store_true')
    args = parser.parse_args()
    for language, names in FILES.items():
        source = PRODUCT / (language + ('.gen' if args.refresh else '.gen.boot')) / PACKAGE
        for name in names:
            if not (source / name).is_file() or (source / name).is_symlink():
                raise ValueError(f'Missing generated merge enum: {source / name}')
    if args.refresh:
        for language, names in FILES.items():
            source = PRODUCT / (language + '.gen') / PACKAGE
            dest = PRODUCT / (language + '.gen.boot') / PACKAGE
            dest.mkdir(parents=True, exist_ok=True)
            for name in names:
                with tempfile.NamedTemporaryFile(dir=dest, delete=False) as temporary:
                    temporary_path = Path(temporary.name)
                shutil.copyfile(source / name, temporary_path)
                os.replace(temporary_path, dest / name)
    print('Common merge enum seeds validated (Java/Python)')

if __name__ == '__main__':
    main()
