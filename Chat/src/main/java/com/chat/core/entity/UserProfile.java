package com.chat.core.entity;

import java.io.Serializable;
import java.util.*;

/**
 * 用户详细信息实体类
 */
public class UserProfile implements Serializable {
    private static final long serialVersionUID = 1L;

    private String username;           // 用户名（唯一标识）
    private String nickname;           // 昵称
    private String avatarPath;         // 头像路径
    private String signature;          // 个性签名
    private String birthday;           // 生日
    private String email;              // 邮箱
    private String phone;              // 电话
    private Gender gender;             // 性别
    private long registerTime;         // 注册时间
    private long lastLoginTime;        // 最后登录时间

    // 好友相关
    private Set<String> friendList;    // 好友列表（用户名集合）
    private Map<String, FriendInfo> friendInfoMap;  // 好友备注信息

    public enum Gender {
        MALE("男"), FEMALE("女"), UNKNOWN("保密");

        private final String label;
        Gender(String label) { this.label = label; }
        public String getLabel() { return label; }
    }

    /**
     * 好友信息类
     */
    public static class FriendInfo implements Serializable {
        private static final long serialVersionUID = 1L;

        private String username;       // 好友用户名
        private String remark;         // 备注名
        private String group;          // 分组
        private long addTime;          // 添加时间

        public FriendInfo(String username) {
            this.username = username;
            this.remark = "";
            this.group = "我的好友";
            this.addTime = System.currentTimeMillis();
        }

        public String getUsername() { return username; }
        public String getRemark() { return remark; }
        public void setRemark(String remark) { this.remark = remark; }
        public String getGroup() { return group; }
        public void setGroup(String group) { this.group = group; }
        public long getAddTime() { return addTime; }

        public String getDisplayName() {
            return (remark != null && !remark.isEmpty()) ? remark : username;
        }
    }

    public UserProfile(String username) {
        this.username = username;
        this.nickname = username;
        this.avatarPath = "default_avatar.png";
        this.signature = "这个人很懒，什么都没写~";
        this.birthday = "";
        this.email = "";
        this.phone = "";
        this.gender = Gender.UNKNOWN;
        this.registerTime = System.currentTimeMillis();
        this.lastLoginTime = System.currentTimeMillis();
        this.friendList = new HashSet<>();
        this.friendInfoMap = new HashMap<>();
    }

    // Getters and Setters
    public String getUsername() { return username; }
    public String getNickname() { return nickname; }
    public void setNickname(String nickname) { this.nickname = nickname; }
    public String getAvatarPath() { return avatarPath; }
    public void setAvatarPath(String avatarPath) { this.avatarPath = avatarPath; }
    public String getSignature() { return signature; }
    public void setSignature(String signature) { this.signature = signature; }
    public String getBirthday() { return birthday; }
    public void setBirthday(String birthday) { this.birthday = birthday; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public Gender getGender() { return gender; }
    public void setGender(Gender gender) { this.gender = gender; }
    public long getRegisterTime() { return registerTime; }
    public long getLastLoginTime() { return lastLoginTime; }
    public void updateLastLoginTime() { this.lastLoginTime = System.currentTimeMillis(); }

    // 好友管理方法
    public Set<String> getFriendList() { return new HashSet<>(friendList); }

    public boolean addFriend(String friendUsername) {
        if (friendList.add(friendUsername)) {
            friendInfoMap.putIfAbsent(friendUsername, new FriendInfo(friendUsername));
            return true;
        }
        return false;
    }

    public boolean removeFriend(String friendUsername) {
        friendInfoMap.remove(friendUsername);
        return friendList.remove(friendUsername);
    }

    public boolean isFriend(String username) {
        return friendList.contains(username);
    }

    public FriendInfo getFriendInfo(String friendUsername) {
        return friendInfoMap.get(friendUsername);
    }

    public void setFriendRemark(String friendUsername, String remark) {
        FriendInfo info = friendInfoMap.get(friendUsername);
        if (info != null) {
            info.setRemark(remark);
        }
    }

    public void setFriendGroup(String friendUsername, String group) {
        FriendInfo info = friendInfoMap.get(friendUsername);
        if (info != null) {
            info.setGroup(group);
        }
    }

    /**
     * 序列化为字符串（用于网络传输）
     */
    public String toTransferString() {
        return String.format("%s|||%s|||%s|||%s|||%s|||%s|||%s|||%s",
                username, nickname, avatarPath, signature,
                birthday, email, phone, gender.name());
    }

    /**
     * 从传输字符串反序列化
     */
    public static UserProfile fromTransferString(String str) {
        if (str == null || str.isEmpty()) return null;
        String[] parts = str.split("\\|\\|\\|");
        if (parts.length < 8) return null;

        UserProfile profile = new UserProfile(parts[0]);
        profile.setNickname(parts[1]);
        profile.setAvatarPath(parts[2]);
        profile.setSignature(parts[3]);
        profile.setBirthday(parts[4]);
        profile.setEmail(parts[5]);
        profile.setPhone(parts[6]);
        profile.setGender(Gender.valueOf(parts[7]));

        return profile;
    }

    @Override
    public String toString() {
        return String.format("UserProfile{username='%s', nickname='%s', friends=%d}",
                username, nickname, friendList.size());
    }
}