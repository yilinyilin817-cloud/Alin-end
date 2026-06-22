import React, { useEffect, useState } from 'react';
import { motion, AnimatePresence } from 'framer-motion';
import { useNavigate } from 'react-router-dom';
import { Plus, Edit, Trash, MessageCircle, ArrowLeft } from 'lucide-react';
import IOSCard from '../components/ui/IOSCard';
import IOSButton from '../components/ui/IOSButton';
import IOSModal from '../components/ui/IOSModal';
import IOSInput from '../components/ui/IOSInput';
import IOSLoading from '../components/ui/IOSLoading';
import { useChatStore } from '../stores/chatStore';
import { Character } from '../types';

const CharactersPage: React.FC = () => {
  const navigate = useNavigate();
  const { 
    characters, 
    isLoading, 
    error,
    fetchCharacters, 
    createCharacter, 
    updateCharacter, 
    deleteCharacter 
  } = useChatStore();
  
  const [showCreateModal, setShowCreateModal] = useState(false);
  const [showEditModal, setShowEditModal] = useState(false);
  const [showDeleteModal, setShowDeleteModal] = useState(false);
  const [selectedCharacter, setSelectedCharacter] = useState<Character | null>(null);
  const [newName, setNewName] = useState('');
  const [newPersonality, setNewPersonality] = useState('');
  
  useEffect(() => {
    fetchCharacters();
  }, [fetchCharacters]);
  
  const handleCreate = async () => {
    if (!newName.trim()) return;
    
    await createCharacter(newName.trim(), newPersonality.trim());
    setShowCreateModal(false);
    setNewName('');
    setNewPersonality('');
  };
  
  const handleEdit = async () => {
    if (!selectedCharacter || !newName.trim()) return;
    
    await updateCharacter({
      ...selectedCharacter,
      name: newName.trim(),
      personality: newPersonality.trim(),
    });
    setShowEditModal(false);
    setSelectedCharacter(null);
    setNewName('');
    setNewPersonality('');
  };
  
  const handleDelete = async () => {
    if (!selectedCharacter) return;
    
    await deleteCharacter(selectedCharacter.id);
    setShowDeleteModal(false);
    setSelectedCharacter(null);
  };
  
  const openEditModal = (character: Character) => {
    setSelectedCharacter(character);
    setNewName(character.name);
    setNewPersonality(character.personality);
    setShowEditModal(true);
  };
  
  const openDeleteModal = (character: Character) => {
    setSelectedCharacter(character);
    setShowDeleteModal(true);
  };
  
  if (isLoading && characters.length === 0) {
    return <IOSLoading fullScreen text="加载角色列表..." />;
  }
  
  return (
    <div className="min-h-screen bg-gray-50 pb-20">
      {/* 顶部导航栏 */}
      <motion.header
        className="sticky top-0 z-40 bg-white/80 backdrop-blur-lg border-b border-gray-100"
        initial={{ y: -20, opacity: 0 }}
        animate={{ y: 0, opacity: 1 }}
      >
        <div className="flex items-center justify-between px-4 py-3">
          <div className="flex items-center">
            <motion.button
              className="p-2 -ml-2 rounded-full text-gray-600 hover:text-gray-900 hover:bg-gray-100"
              onClick={() => navigate(-1)}
              whileHover={{ scale: 1.05 }}
              whileTap={{ scale: 0.95 }}
            >
              <ArrowLeft className="w-6 h-6" />
            </motion.button>
            
            <h1 className="ml-3 text-lg font-semibold text-gray-900">
              我的角色
            </h1>
          </div>
          
          <motion.button
            className="p-2 rounded-full text-blue-500 hover:text-blue-600 hover:bg-blue-50"
            onClick={() => setShowCreateModal(true)}
            whileHover={{ scale: 1.05 }}
            whileTap={{ scale: 0.95 }}
          >
            <Plus className="w-6 h-6" />
          </motion.button>
        </div>
      </motion.header>
      
      <div className="p-4">
        {error && (
          <motion.div
            className="p-3 bg-red-50 border border-red-200 rounded-xl text-red-600 text-sm mb-4"
            initial={{ opacity: 0, y: -10 }}
            animate={{ opacity: 1, y: 0 }}
          >
            {error}
          </motion.div>
        )}
        
        {characters.length === 0 ? (
          <motion.div
            initial={{ opacity: 0, y: 20 }}
            animate={{ opacity: 1, y: 0 }}
          >
            <IOSCard variant="filled" padding="lg" rounded="xl">
              <div className="text-center py-12">
                <div className="w-20 h-20 bg-gray-100 rounded-full flex items-center justify-center mx-auto mb-4">
                  <MessageCircle className="w-10 h-10 text-gray-400" />
                </div>
                <h2 className="text-xl font-semibold text-gray-900 mb-2">
                  还没有创建角色
                </h2>
                <p className="text-gray-500 mb-6">
                  创建一个AI伴侣，开始你的聊天之旅
                </p>
                <IOSButton
                  variant="primary"
                  size="lg"
                  onClick={() => setShowCreateModal(true)}
                  icon={<Plus className="w-5 h-5" />}
                >
                  创建第一个角色
                </IOSButton>
              </div>
            </IOSCard>
          </motion.div>
        ) : (
          <div className="space-y-4">
            {characters.map((character, index) => (
              <motion.div
                key={character.id}
                initial={{ opacity: 0, y: 20 }}
                animate={{ opacity: 1, y: 0 }}
                transition={{ delay: index * 0.1 }}
              >
                <IOSCard variant="elevated" padding="lg" rounded="xl">
                  <div className="flex items-center">
                    <div className="w-16 h-16 bg-gradient-to-br from-pink-400 to-red-500 rounded-full flex items-center justify-center">
                      <span className="text-white text-2xl font-bold">
                        {character.name.charAt(0)}
                      </span>
                    </div>
                    
                    <div className="ml-4 flex-1">
                      <h3 className="text-lg font-semibold text-gray-900">
                        {character.name}
                      </h3>
                      <p className="text-sm text-gray-500 mt-1">
                        {character.personality || '暂无性格描述'}
                      </p>
                      <div className="flex items-center mt-2 space-x-4">
                        <span className="text-xs text-gray-400">
                          好感度 {character.affinity}
                        </span>
                        {character.isActive && (
                          <span className="px-2 py-1 bg-green-100 text-green-800 text-xs font-medium rounded-full">
                            活跃
                          </span>
                        )}
                      </div>
                    </div>
                    
                    <div className="flex flex-col space-y-2">
                      <motion.button
                        className="p-2 rounded-full text-blue-500 hover:text-blue-600 hover:bg-blue-50"
                        onClick={() => navigate(`/chat/${character.id}`)}
                        whileHover={{ scale: 1.1 }}
                        whileTap={{ scale: 0.9 }}
                      >
                        <MessageCircle className="w-5 h-5" />
                      </motion.button>
                      
                      <motion.button
                        className="p-2 rounded-full text-gray-400 hover:text-gray-600 hover:bg-gray-100"
                        onClick={() => openEditModal(character)}
                        whileHover={{ scale: 1.1 }}
                        whileTap={{ scale: 0.9 }}
                      >
                        <Edit className="w-5 h-5" />
                      </motion.button>
                      
                      <motion.button
                        className="p-2 rounded-full text-red-400 hover:text-red-600 hover:bg-red-50"
                        onClick={() => openDeleteModal(character)}
                        whileHover={{ scale: 1.1 }}
                        whileTap={{ scale: 0.9 }}
                      >
                        <Trash className="w-5 h-5" />
                      </motion.button>
                    </div>
                  </div>
                </IOSCard>
              </motion.div>
            ))}
          </div>
        )}
      </div>
      
      {/* 创建角色模态框 */}
      <IOSModal
        isOpen={showCreateModal}
        onClose={() => setShowCreateModal(false)}
        title="创建新角色"
      >
        <div className="space-y-4">
          <IOSInput
            type="text"
            placeholder="角色名称"
            value={newName}
            onChange={(e) => setNewName(e.target.value)}
            fullWidth
            size="lg"
          />
          
          <IOSInput
            type="text"
            placeholder="性格描述（可选）"
            value={newPersonality}
            onChange={(e) => setNewPersonality(e.target.value)}
            fullWidth
            size="lg"
          />
          
          <div className="flex space-x-3 pt-4">
            <IOSButton
              variant="outline"
              size="lg"
              fullWidth
              onClick={() => setShowCreateModal(false)}
            >
              取消
            </IOSButton>
            <IOSButton
              variant="primary"
              size="lg"
              fullWidth
              onClick={handleCreate}
              loading={isLoading}
            >
              创建
            </IOSButton>
          </div>
        </div>
      </IOSModal>
      
      {/* 编辑角色模态框 */}
      <IOSModal
        isOpen={showEditModal}
        onClose={() => setShowEditModal(false)}
        title="编辑角色"
      >
        <div className="space-y-4">
          <IOSInput
            type="text"
            placeholder="角色名称"
            value={newName}
            onChange={(e) => setNewName(e.target.value)}
            fullWidth
            size="lg"
          />
          
          <IOSInput
            type="text"
            placeholder="性格描述（可选）"
            value={newPersonality}
            onChange={(e) => setNewPersonality(e.target.value)}
            fullWidth
            size="lg"
          />
          
          <div className="flex space-x-3 pt-4">
            <IOSButton
              variant="outline"
              size="lg"
              fullWidth
              onClick={() => setShowEditModal(false)}
            >
              取消
            </IOSButton>
            <IOSButton
              variant="primary"
              size="lg"
              fullWidth
              onClick={handleEdit}
              loading={isLoading}
            >
              保存
            </IOSButton>
          </div>
        </div>
      </IOSModal>
      
      {/* 删除确认模态框 */}
      <IOSModal
        isOpen={showDeleteModal}
        onClose={() => setShowDeleteModal(false)}
        title="确认删除"
      >
        <div className="space-y-4">
          <p className="text-gray-600">
            确定要删除角色 "{selectedCharacter?.name}" 吗？此操作不可撤销。
          </p>
          
          <div className="flex space-x-3 pt-4">
            <IOSButton
              variant="outline"
              size="lg"
              fullWidth
              onClick={() => setShowDeleteModal(false)}
            >
              取消
            </IOSButton>
            <IOSButton
              variant="danger"
              size="lg"
              fullWidth
              onClick={handleDelete}
              loading={isLoading}
            >
              删除
            </IOSButton>
          </div>
        </div>
      </IOSModal>
    </div>
  );
};

export default CharactersPage;