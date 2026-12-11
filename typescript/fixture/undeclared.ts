// Subpaths the package doesn't declare in "exports": each import must fail to resolve.
import type { paths as other } from '@esistegalaber/build-bruh-contract/other';
import type { paths as file } from '@esistegalaber/build-bruh-contract/api.d.ts';

export type Other = other;
export type File = file;
