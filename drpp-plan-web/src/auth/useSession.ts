import { useQuery } from '@tanstack/react-query';
import { bff } from '../api/bff';
import { useAuth } from './auth';

/** Messages for ccm-user-management's reason codes. */
export const ACCESS_MESSAGES: Record<string, string> = {
  USER_NOT_FOUND: "Your sign-in worked, but you don't have an account on this platform yet. Ask your plan services contact to set one up.",
  USER_PENDING_ACTIVATION: 'Your account is being set up. You can sign in once onboarding is finished.',
  USER_SUSPENDED: 'Your account is paused. Please contact plan services.',
  USER_DISABLED: 'Your account is closed. Please contact plan services.',
  ROLE_MISMATCH: 'Your sign-in group does not match your platform role. Please contact plan services.',
  NO_EMPLOYER_ACCESS: 'No employers are assigned to you yet. Please contact plan services.',
};

/** Step 2 after sign-in: ask ccm-user-management (through the BFF) whether this user may continue. */
export function useSession() {
  const auth = useAuth();
  return useQuery({
    queryKey: ['session', auth.devUser, auth.userName],
    queryFn: () => bff.session(auth.authHeaders),
    enabled: auth.signedIn,
    staleTime: 60_000,
  });
}
