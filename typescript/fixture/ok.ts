// What a consumer such as the UI writes: both contracts through the declared subpaths.
import type { paths as api } from '@esistegalaber/build-bruh-contract/api';
import type { paths as user } from '@esistegalaber/build-bruh-contract/user';

export type GetBuild = api['/api/v1/builds/{buildId}']['get'];
export type CurrentUser = user['/api/auth/user']['get'];

export const buildPath: keyof api = '/api/v1/builds/{buildId}';
export const userPath: keyof user = '/api/auth/user';
