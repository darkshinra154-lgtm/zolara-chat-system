import { Injectable } from '@nestjs/common';
import { FirebaseService } from '../firebase/firebase.service';
import {
  COLLECTIONS,
  ConversationType,
  FriendshipStatus,
  toDate,
  toIsoString,
} from '../firebase/firestore-types';
import {
  DashboardResponseDto,
  UserRankingDto,
  UserStatisticsDto,
} from './dto/dashboard-response.dto';

@Injectable()
export class DashboardService {
  constructor(private readonly firebase: FirebaseService) {}

  async getDashboardStats(): Promise<DashboardResponseDto> {
    const now = new Date();
    const startOfToday = new Date(
      now.getFullYear(),
      now.getMonth(),
      now.getDate(),
    );
    const weekAgo = new Date(now.getTime() - 7 * 24 * 60 * 60 * 1000);

    const [profilesSnap, conversationsSnap, postsSnap, callsSnap] =
      await Promise.all([
        this.firebase.db.collection(COLLECTIONS.PUBLIC_PROFILES).get(),
        this.firebase.db.collection(COLLECTIONS.CONVERSATIONS).get(),
        this.firebase.db.collection(COLLECTIONS.POSTS).get(),
        this.firebase.db.collection(COLLECTIONS.CALLS).get(),
      ]);

    const profiles = profilesSnap.docs.map((d) => ({ id: d.id, ...d.data() }));
    const conversations = conversationsSnap.docs.map((d) => ({
      id: d.id,
      ...d.data(),
    }));
    const groupConversations = conversations.filter(
      (c: Record<string, unknown>) => c.type === ConversationType.GROUP,
    );

    const activeUsers = profiles.filter((p: Record<string, unknown>) => {
      if (p.isOnline) return true;
      const seen = toDate(p.lastSeenAt);
      return seen !== null && seen >= weekAgo;
    }).length;

    const newUsersToday = profiles.filter((p: Record<string, unknown>) => {
      const created = toDate(p.createdAt);
      return created !== null && created >= startOfToday;
    }).length;

    const newUsersThisWeek = profiles.filter((p: Record<string, unknown>) => {
      const created = toDate(p.createdAt);
      return created !== null && created >= weekAgo;
    }).length;

    // Sample last 7 days buckets
    const labels: string[] = [];
    const newUsersSeries: number[] = [];
    const activeUsersSeries: number[] = [];
    const messagesSeries: number[] = [];
    const groupMessagesSeries: number[] = [];
    const activeGroupsSeries: number[] = [];

    for (let i = 6; i >= 0; i--) {
      const dayStart = new Date(startOfToday.getTime() - i * 86400000);
      const dayEnd = new Date(dayStart.getTime() + 86400000);
      labels.push(
        dayStart.toLocaleDateString('en-US', { month: 'short', day: 'numeric' }),
      );
      newUsersSeries.push(
        profiles.filter((p: Record<string, unknown>) => {
          const c = toDate(p.createdAt);
          return c !== null && c >= dayStart && c < dayEnd;
        }).length,
      );
      activeUsersSeries.push(
        profiles.filter((p: Record<string, unknown>) => {
          const seen = toDate(p.lastSeenAt);
          return seen !== null && seen >= dayStart && seen < dayEnd;
        }).length,
      );
      messagesSeries.push(
        conversations.filter((c: Record<string, unknown>) => {
          const last = toDate(c.lastMessageAt);
          return last !== null && last >= dayStart && last < dayEnd;
        }).length,
      );
      const activeGroupsToday = groupConversations.filter(
        (c: Record<string, unknown>) => {
          const last = toDate(c.lastMessageAt);
          return last !== null && last >= dayStart && last < dayEnd;
        },
      ).length;
      activeGroupsSeries.push(activeGroupsToday);
      groupMessagesSeries.push(activeGroupsToday);
    }

    const totalGroupMembers = groupConversations.reduce(
      (acc: number, c: Record<string, unknown>) => {
        const members = Array.isArray(c.memberUids) ? c.memberUids.length : 0;
        return acc + members;
      },
      0,
    );

    const activeGroups = groupConversations.filter(
      (c: Record<string, unknown>) => {
        const last = toDate(c.lastMessageAt);
        return last !== null && last >= weekAgo;
      },
    ).length;

    const totalMessagesProxy = conversations.filter(
      (c: Record<string, unknown>) => Boolean(c.lastMessageAt),
    ).length + postsSnap.size;
    const messagesToday = conversations.filter((c: Record<string, unknown>) => {
      const last = toDate(c.lastMessageAt);
      return last !== null && last >= startOfToday;
    }).length;
    const messagesThisWeek = conversations.filter(
      (c: Record<string, unknown>) => {
        const last = toDate(c.lastMessageAt);
        return last !== null && last >= weekAgo;
      },
    ).length;

    return {
      userStats: {
        totalUsers: profiles.length,
        activeUsers,
        newUsersToday,
        newUsersThisWeek,
      },
      messageStats: {
        totalMessages: totalMessagesProxy + callsSnap.size,
        messagesToday,
        messagesThisWeek,
      },
      groupChatStats: {
        totalGroups: groupConversations.length,
        activeGroups,
        averageGroupSize:
          groupConversations.length > 0
            ? Math.round((totalGroupMembers / groupConversations.length) * 10) /
              10
            : 0,
        groupMessagesToday: groupConversations.filter(
          (c: Record<string, unknown>) => {
            const last = toDate(c.lastMessageAt);
            return last !== null && last >= startOfToday;
          },
        ).length,
      },
      chartData: {
        userGrowth: {
          labels,
          newUsers: newUsersSeries,
          activeUsers: activeUsersSeries,
        },
        messageActivity: {
          labels,
          messages: messagesSeries,
          groupMessages: groupMessagesSeries,
        },
        groupChatActivity: {
          labels,
          activeGroups: activeGroupsSeries,
          messagesPerGroup: activeGroupsSeries,
        },
        performanceMetrics: {
          labels,
          responseTime: labels.map(() => 0),
          uptime: labels.map(() => 100),
        },
      },
      lastUpdated: now,
    };
  }

  async getUserStatistics(): Promise<UserStatisticsDto> {
    const dashboard = await this.getDashboardStats();
    const [pubSnap, privSnap, convSnap, friendSnap] = await Promise.all([
      this.firebase.db.collection(COLLECTIONS.PUBLIC_PROFILES).get(),
      this.firebase.db.collection(COLLECTIONS.USERS).get(),
      this.firebase.db.collection(COLLECTIONS.CONVERSATIONS).get(),
      this.firebase.db
        .collection(COLLECTIONS.FRIENDSHIPS)
        .where('status', '==', FriendshipStatus.ACCEPTED)
        .get(),
    ]);

    const privMap = new Map<string, FirebaseFirestore.DocumentData>();
    privSnap.forEach((doc) => privMap.set(doc.id, doc.data()));

    const groupCounts = new Map<string, number>();
    const msgCounts = new Map<string, number>();
    convSnap.forEach((doc) => {
      const data = doc.data();
      const members = Array.isArray(data.memberUids)
        ? (data.memberUids as string[])
        : [];
      if (data.type === ConversationType.GROUP) {
        for (const uid of members) {
          groupCounts.set(uid, (groupCounts.get(uid) ?? 0) + 1);
        }
      }
      if (typeof data.lastMessageSenderId === 'string') {
        msgCounts.set(
          data.lastMessageSenderId,
          (msgCounts.get(data.lastMessageSenderId) ?? 0) + 1,
        );
      }
    });

    const friendCounts = new Map<string, number>();
    friendSnap.forEach((doc) => {
      const participants = Array.isArray(doc.data().participantUids)
        ? (doc.data().participantUids as string[])
        : [];
      for (const uid of participants) {
        friendCounts.set(uid, (friendCounts.get(uid) ?? 0) + 1);
      }
    });

    const rankings: UserRankingDto[] = pubSnap.docs.map((doc) => {
      const pub = doc.data();
      const priv = privMap.get(doc.id) ?? {};
      const messagesSent = msgCounts.get(doc.id) ?? 0;
      const groupsJoined = groupCounts.get(doc.id) ?? 0;
      const friendsCount = friendCounts.get(doc.id) ?? 0;
      const engagementScore =
        messagesSent * 3 + groupsJoined * 5 + friendsCount * 2;
      return {
        id: doc.id,
        name: pub.fullName ?? 'Digital Chat User',
        email: priv.email ?? '',
        avatar: pub.profilePictureUrl ?? undefined,
        messagesSent,
        groupsJoined,
        activeTime: pub.isOnline ? 1 : 0,
        friendsCount,
        joinedDate: toIsoString(pub.createdAt) ?? new Date().toISOString(),
        lastActive: toIsoString(pub.lastSeenAt) ?? new Date().toISOString(),
        engagementScore,
      };
    });

    const totalUsers = Math.max(rankings.length, 1);
    const totalMessages = rankings.reduce((s, r) => s + r.messagesSent, 0);
    const totalGroups = rankings.reduce((s, r) => s + r.groupsJoined, 0);

    return {
      userStats: dashboard.userStats,
      topUsers: {
        byMessages: [...rankings]
          .sort((a, b) => b.messagesSent - a.messagesSent)
          .slice(0, 10),
        byGroups: [...rankings]
          .sort((a, b) => b.groupsJoined - a.groupsJoined)
          .slice(0, 10),
        byActiveTime: [...rankings]
          .sort((a, b) => b.activeTime - a.activeTime)
          .slice(0, 10),
        byEngagement: [...rankings]
          .sort((a, b) => b.engagementScore - a.engagementScore)
          .slice(0, 10),
      },
      engagementMetrics: {
        averageSessionTime: 0,
        averageMessagesPerUser: Math.round((totalMessages / totalUsers) * 10) / 10,
        averageGroupsPerUser: Math.round((totalGroups / totalUsers) * 10) / 10,
        mostActiveHour: 12,
      },
    };
  }
}
